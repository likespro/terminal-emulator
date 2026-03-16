package eth.likespro.jetbrains.eth.likespro.terminal.cell

import eth.likespro.jetbrains.eth.likespro.terminal.Color

data class CellAttributes(
    val foreground: Color,
    val background: Color,

    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val blink: Boolean,
    val reverse: Boolean,
    val hidden: Boolean,
) {
    companion object {
        val DEFAULT
            get() = CellAttributes(Color(0, 0, 0), Color(0, 0, 0), false, false, false, false, false, false)
    }
}