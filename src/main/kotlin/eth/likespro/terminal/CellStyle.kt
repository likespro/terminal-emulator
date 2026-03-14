package eth.likespro.jetbrains.eth.likespro.terminal

data class CellStyle(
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
            get() = CellStyle(Color(0, 0, 0), Color(0, 0, 0), false, false, false, false, false, false)
    }
}