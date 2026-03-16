package eth.likespro.jetbrains.eth.likespro.terminal

class TerminalBuffer(
    val screenDimensions: Dimensions,
    val scrollbackHeight: Int,
) {
    var currentCellStyle: CellStyle = CellStyle.DEFAULT

    val cursor: Cursor = Cursor(Position(screenDimensions.width, screenDimensions.height))

    val content: CellGrid = CellGrid(rowWidth = screenDimensions.width)

    val scrollback: CellGrid
        get() = content.dropLast(screenDimensions.height).takeLast(scrollbackHeight)

    val screen: CellGrid
        get() = content.takeLast(screenDimensions.height)

    var wrapPending: Boolean = false


    fun write(text: String, insertMode: Boolean = true) =
        if(insertMode) insert(text)
        else override(text)

    fun override(text: String) {
        text.forEach { char ->
            when (char) {
                '\r' -> {
                    // Carriage Return: Move cursor to column 0 of current line
                    cursor.moveToStart()
                    wrapPending = false
                }
                '\n' -> {
                    // Line Feed: Move cursor down one line (VT100: same column)
                    wrapPending = false
                    if(cursor.position.y == screenDimensions.height - 1) content.addRow()
                    else cursor.moveDown()
                }
                '\b' -> {
                    // Backspace: Move cursor left one position (non-destructive in VT100)
                    wrapPending = false
                    if(cursor.position.x > 0) cursor.moveLeft()
                }
                '\t' -> {
                    // Tab: Move to next tab stop (every 8 columns in VT100)
                    wrapPending = false
                    val nextTabStop = ((cursor.position.x / 8) + 1) * 8
                    if(nextTabStop < screenDimensions.width) {
                        cursor.position = Position(nextTabStop, cursor.position.y)
                    } else {
                        cursor.position = Position(screenDimensions.width - 1, cursor.position.y)
                    }
                }
                in '\u0000'..'\u001F' -> {
                    // Ignore other control characters (except those handled above)
                }
                else -> {
                    // Handle pending wrap before writing character
                    if(wrapPending) {
                        content[cursor.position.y].wrapped = true
                        cursor.moveToStart()

                        if(cursor.position.y == screenDimensions.height - 1) content.addRow()
                        else cursor.moveDown()

                        content[cursor.position.y].wrapping = true
                        wrapPending = false
                    }

                    // Write character at cursor position
                    content[cursor] = Cell(char.toString(), currentCellStyle, width = 1)

                    // Advance cursor or set wrap pending
                    if(cursor.position.x == screenDimensions.width - 1) {
                        wrapPending = true
                    } else {
                        cursor.moveRight()
                    }
                }
            }
        }
    }

    fun insert(text: String) {
        TODO()
    }
}