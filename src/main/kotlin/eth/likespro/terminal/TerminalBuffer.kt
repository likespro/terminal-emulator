package eth.likespro.jetbrains.eth.likespro.terminal

import eth.likespro.jetbrains.eth.likespro.terminal.cell.Cell
import eth.likespro.jetbrains.eth.likespro.terminal.cell.CellAttributes
import eth.likespro.jetbrains.eth.likespro.terminal.cell.CellGrid
import eth.likespro.jetbrains.eth.likespro.terminal.cell.CellRow

class TerminalBuffer(
    val screenDimensions: Dimensions,
    val scrollbackHeight: Int,
) {
    var currentCellAttributes: CellAttributes = CellAttributes.DEFAULT

    val cursor: Cursor = Cursor(Position(screenDimensions.width - 1, screenDimensions.height - 1))

    val content: CellGrid = CellGrid(rowWidth = screenDimensions.width)

    val scrollback: CellGrid
        get() {
            val totalRows = content.rows.size
            val screenStart = maxOf(0, totalRows - screenDimensions.height)
            val scrollbackStart = maxOf(0, screenStart - scrollbackHeight)
            return if (scrollbackStart < screenStart) {
                content.copy(_rows = content.rows.subList(scrollbackStart, screenStart).toMutableList())
            } else {
                content.copy(_rows = mutableListOf())
            }
        }

    val screen: CellGrid
        get() {
            val totalRows = content.rows.size
            val screenStart = maxOf(0, totalRows - screenDimensions.height)
            val screenRows = content.rows.subList(screenStart, totalRows).toMutableList()
            
            // Pad with empty rows if we don't have enough
            while (screenRows.size < screenDimensions.height) {
                screenRows.add(CellRow.ofEmptyCells(screenDimensions.width, CellAttributes.DEFAULT))
            }
            
            return CellGrid(rowWidth = screenDimensions.width, _rows = screenRows)
        }

    var wrapPending: Boolean = false

    init {
        // Initialize with one empty row
        content.addRow()
    }
    
    private fun ensureRowExists(rowIndex: Int) {
        while (content.rows.size <= rowIndex) {
            content.addRow()
            // Update cursor limits as we add rows
            cursor.positionLimits = Position(screenDimensions.width - 1, content.rows.size - 1)
        }
    }


    fun write(text: String, insertMode: Boolean = true) =
        if(insertMode) insert(text)
        else override(text)

    fun override(text: String) {
        text.forEach { char ->
            when (char) {
                '\r' -> handleCarriageReturn()
                '\n' -> handleLineFeed()
                '\b' -> handleBackspace()
                '\t' -> handleTab()
                in '\u0000'..'\u001F' -> {} // Ignore other control characters
                else -> handlePrintableCharacter(char)
            }
        }
    }

    private fun handleCarriageReturn() {
        cursor.moveToStart()
        wrapPending = false
    }

    private fun handleLineFeed() {
        wrapPending = false
        if(cursor.position.y >= content.rows.size - 1) {
            content.addRow()
            // Update cursor limits to allow movement to new row
            cursor.positionLimits = Position(screenDimensions.width - 1, content.rows.size - 1)
            cursor.moveDown()
        }
        else cursor.moveDown()
    }

    private fun handleBackspace() {
        wrapPending = false
        if(cursor.position.x > 0) cursor.moveLeft()
    }

    private fun handleTab() {
        wrapPending = false
        val nextTabStop = ((cursor.position.x / 8) + 1) * 8
        if(nextTabStop < screenDimensions.width) {
            cursor.position = Position(nextTabStop, cursor.position.y)
        } else {
            cursor.position = Position(screenDimensions.width - 1, cursor.position.y)
        }
    }

    private fun handlePrintableCharacter(char: Char) {
        if(wrapPending) {
            wrapToNextLine()
        }

        ensureRowExists(cursor.position.y)
        content[cursor] = Cell(char.toString(), currentCellAttributes, width = 1)

        if(cursor.position.x == screenDimensions.width - 1) {
            wrapPending = true
        } else {
            cursor.moveRight()
        }
    }

    private fun wrapToNextLine() {
        content[cursor.position.y].wrapped = true
        cursor.moveToStart()

        if(cursor.position.y >= content.rows.size - 1) {
            content.addRow()
            // Update cursor limits to allow movement to new row
            cursor.positionLimits = Position(screenDimensions.width - 1, content.rows.size - 1)
        }
        cursor.moveDown()

        ensureRowExists(cursor.position.y)
        content[cursor.position.y].wrapping = true
        wrapPending = false
    }

    fun insert(text: String) {
        text.forEach { char ->
            when (char) {
                '\r' -> handleCarriageReturn()
                '\n' -> handleLineFeed()
                '\b' -> handleBackspace()
                '\t' -> handleTab()
                in '\u0000'..'\u001F' -> {} // Ignore other control characters
                else -> insertPrintableCharacter(char)
            }
        }
    }

    private fun insertPrintableCharacter(char: Char) {
        if(wrapPending) {
            wrapToNextLine()
        }

        ensureRowExists(cursor.position.y)
        content[cursor.position.y].insertAt(cursor.position.x, Cell(char.toString(), currentCellAttributes, width = 1))

        if(cursor.position.x == screenDimensions.width - 1) {
            wrapPending = true
        } else {
            cursor.moveRight()
        }
    }

    // Content Access Methods

    /**
     * Get the character at a specific position
     * @param position The position to query
     * @param fromScrollback If true, position is relative to scrollback; if false, relative to screen
     * @return The character at the position, or null if out of bounds
     */
    fun getCharacterAt(position: Position, fromScrollback: Boolean = false): String? {
        val grid = if (fromScrollback) scrollback else screen
        return if (position.y in grid.rows.indices && position.x in 0 until screenDimensions.width) {
            grid.rows[position.y].cells.getOrNull(position.x)?.character ?: ""
        } else {
            null
        }
    }

    /**
     * Get the cell style/attributes at a specific position
     * @param position The position to query
     * @param fromScrollback If true, position is relative to scrollback; if false, relative to screen
     * @return The cell style at the position, or null if out of bounds
     */
    fun getAttributesAt(position: Position, fromScrollback: Boolean = false): CellAttributes? {
        val grid = if (fromScrollback) scrollback else screen
        return if (position.y in grid.rows.indices && position.x in 0 until screenDimensions.width) {
            grid.rows[position.y].cells.getOrNull(position.x)?.style
        } else {
            null
        }
    }

    /**
     * Get a line as a string
     * @param lineIndex The line index to get
     * @param fromScrollback If true, lineIndex is relative to scrollback; if false, relative to screen
     * @return The line as a string, or null if out of bounds
     */
    fun getLineAsString(lineIndex: Int, fromScrollback: Boolean = false): String? {
        val grid = if (fromScrollback) scrollback else screen
        return if (lineIndex in grid.rows.indices) {
            grid.rows[lineIndex].cells.joinToString("") { it.character }
        } else {
            null
        }
    }

    /**
     * Get the entire screen content as a string
     * @return All screen content with newlines between rows
     */
    fun getScreenContentAsString(): String {
        return screen.rows.joinToString("\n") { row ->
            row.cells.joinToString("") { it.character }
        }
    }

    /**
     * Get the entire screen + scrollback content as a string
     * @return All content with newlines between rows, scrollback first then screen
     */
    fun getAllContentAsString(): String {
        val allRows = scrollback.rows + screen.rows
        return allRows.joinToString("\n") { row ->
            row.cells.joinToString("") { it.character }
        }
    }

    // Screen Control Methods

    /**
     * Insert an empty line at the bottom of the screen
     * This adds a new empty row to the content, which pushes the screen up
     */
    fun insertEmptyLineAtBottom() {
        content.addRow()
        // Update cursor limits to allow movement to new row
        cursor.positionLimits = Position(screenDimensions.width - 1, content.rows.size - 1)
    }

    /**
     * Clear the entire screen by replacing all visible screen rows with empty rows
     */
    fun clearScreen() {
        val totalRows = content.rows.size
        val screenStart = maxOf(0, totalRows - screenDimensions.height)

        // Replace screen rows with empty rows
        for (i in screenStart until totalRows) {
            content[i] = CellRow.ofEmptyCells(screenDimensions.width, CellAttributes.DEFAULT)
        }
    }

    /**
     * Clear both the screen and scrollback buffer
     * This resets the terminal to a clean state with just one empty row
     */
    fun clearScreenAndScrollback() {
        // Clear all content and reset to initial state
        content.clear()
        content.addRow()

        // Reset cursor to bottom-right
        cursor.position = Position(screenDimensions.width - 1, screenDimensions.height - 1)
        cursor.positionLimits = Position(screenDimensions.width - 1, content.rows.size - 1)

        // Clear wrap pending
        wrapPending = false
    }

    /**
     * Fill a line with a specific character or empty cells
     * @param lineIndex The line index to fill (relative to screen)
     * @param character The character to fill with (default is space for empty)
     * @param attributes The cell attributes/style to apply (default is current style)
     */
    fun fillLine(lineIndex: Int, character: String = " ", attributes: CellAttributes = currentCellAttributes) {
        // Validate line index
        if (lineIndex < 0 || lineIndex >= screenDimensions.height) {
            return
        }

        // Calculate absolute row index in content buffer
        val totalRows = content.rows.size
        val screenStart = maxOf(0, totalRows - screenDimensions.height)
        val absoluteRowIndex = screenStart + lineIndex

        // Ensure the row exists
        ensureRowExists(absoluteRowIndex)

        // Fill the line with the specified character
        val newRow = CellRow.ofEmptyCells(screenDimensions.width, attributes)
        for (i in 0 until screenDimensions.width) {
            newRow[i] = Cell(character, attributes, width = 1)
        }

        // Replace the row in content
        content[absoluteRowIndex] = newRow
    }

    /**
     * Fill a line with empty cells (spaces)
     * @param lineIndex The line index to fill (relative to screen)
     */
    fun clearLine(lineIndex: Int) {
        fillLine(lineIndex, " ", CellAttributes.DEFAULT)
    }
}