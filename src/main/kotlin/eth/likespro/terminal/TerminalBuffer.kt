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
}