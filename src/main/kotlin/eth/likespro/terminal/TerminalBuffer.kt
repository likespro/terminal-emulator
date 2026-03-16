package eth.likespro.jetbrains.eth.likespro.terminal

class TerminalBuffer(
    val screenDimensions: Dimensions,
    val scrollbackHeight: Int,
) {
    var currentCellStyle: CellStyle = CellStyle.DEFAULT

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
            return content.copy(_rows = content.rows.subList(screenStart, totalRows).toMutableList())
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
        content[cursor] = Cell(char.toString(), currentCellStyle, width = 1)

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
        content[cursor.position.y].insertAt(cursor.position.x, Cell(char.toString(), currentCellStyle, width = 1))

        if(cursor.position.x == screenDimensions.width - 1) {
            wrapPending = true
        } else {
            cursor.moveRight()
        }
    }
}