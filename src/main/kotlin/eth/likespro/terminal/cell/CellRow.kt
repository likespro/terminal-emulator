package eth.likespro.jetbrains.eth.likespro.terminal.cell

data class CellRow(
    private val _cells: MutableList<Cell>,
    var wrapped: Boolean = false,
    var wrapping: Boolean = false,
) {
    val cells: List<Cell>
        get() = _cells.toList()

    val width: Int = cells.sumOf { it.width }

    companion object {
        fun ofEmptyCells(width: Int, style: CellAttributes) = CellRow(
            MutableList(width) { Cell(" ", style, 1) }
        )
    }

    operator fun get(index: Int) = cells[index]

    operator fun set(index: Int, value: Cell) {
        _cells[index] = value
    }

    fun insertAt(index: Int, value: Cell) {
        if(index < _cells.size) {
            _cells.add(index, value)
            _cells.removeLast()
        }
    }
}