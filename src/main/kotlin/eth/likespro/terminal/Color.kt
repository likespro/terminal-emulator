package eth.likespro.jetbrains.eth.likespro.terminal

data class Color(
    val red: Int,
    val green: Int,
    val blue: Int,
    val alpha: Int = 255,
) {
    val rgb: Int
        get() = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
}