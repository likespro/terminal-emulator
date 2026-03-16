package eth.likespro.jetbrains.eth.likespro.terminal.cell

import eth.likespro.jetbrains.eth.likespro.terminal.Cursor
import eth.likespro.jetbrains.eth.likespro.terminal.Position

data class CellGrid(
    val rowWidth: Int,
    private val _rows: MutableList<CellRow> = mutableListOf(),
) {
    val rows: List<CellRow>
        get() = _rows

    fun addRow(atIndex: Int = _rows.size, style: CellAttributes = CellAttributes.DEFAULT) {
        _rows.add(atIndex, CellRow.ofEmptyCells(rowWidth, style))
    }

    operator fun get(index: Int) = rows[index]

    operator fun set(index: Int, value: CellRow) {
        _rows[index] = value
    }


    operator fun get(cursor: Cursor) = rows[cursor.position.y][cursor.position.x]

    operator fun get(position: Position) = rows[position.y][position.x]


    operator fun set(cursor: Cursor, value: Cell) = set(cursor.position, value)

    operator fun set(position: Position, value: Cell) {
        rows[position.y][position.x] = value
    }


    fun takeLast(n: Int) = this.copy(_rows = _rows.takeLast(n).toMutableList())

    fun dropLast(n: Int) = this.copy(_rows = _rows.dropLast(n).toMutableList())

    fun clear() {
        _rows.clear()
    }
}