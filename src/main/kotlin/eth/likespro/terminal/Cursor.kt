package eth.likespro.jetbrains.eth.likespro.terminal

data class Cursor(
    var positionLimits: Position,
) {
    var position: Position = Position(0, 0)
        set(value) {
            field = value.copy(
                x = value.x.coerceAtLeast(0).coerceAtMost(positionLimits.x),
                y = value.y.coerceAtLeast(0).coerceAtMost(positionLimits.y),
            )
        }

    fun moveUp(lines: Int = 1) {
        move(Position(0, -lines))
    }

    fun moveDown(lines: Int = 1) {
        move(Position(0, lines))
    }

    fun moveLeft(columns: Int = 1) {
        move(Position(-columns, 0))
    }

    fun moveRight(columns: Int = 1) {
        move(Position(columns, 0))
    }

    fun moveToStart() {
        move(Position(-position.x, 0))
    }

    fun move(offset: Position) {
        position = position.copy(
            x = position.x + offset.x,
            y = position.y + offset.y,
        )
    }
}