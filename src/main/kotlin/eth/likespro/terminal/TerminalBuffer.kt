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
                '\r' -> cursor.moveToStart()
                '\n' -> cursor.moveDown()
                else -> {
                    if(wrapPending) {
                        if(cursor.position.y == screenDimensions.height - 1) content.addRow()
                        cursor.moveToStart()
                        cursor.moveDown()
                    }

                    content[cursor] =
                        Cell(char.toString(), currentCellStyle, width = 1)

                    if(cursor.position.x == screenDimensions.width) wrapPending = true
                    else cursor.moveRight()
                }
            }
        }
    }

    fun insert(text: String) {
        TODO()
    }
}