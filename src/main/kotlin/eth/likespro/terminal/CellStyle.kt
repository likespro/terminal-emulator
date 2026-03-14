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
)