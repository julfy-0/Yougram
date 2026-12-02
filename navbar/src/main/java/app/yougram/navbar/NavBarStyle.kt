package app.yougram.navbar

/** Вид навбара: «таблетка» с отступами по краям или панель во всю ширину, прижатая к низу. */
enum class NavBarStyle(val key: String, val title: String, val hint: String) {
    Floating("floating", "Обычный", "Парящая «таблетка» с отступами от краёв экрана"),
    Attached("attached", "Прилегающий", "Панель во всю ширину, прижата к низу, верхние углы скруглены");

    companion object {
        val DEFAULT = Floating

        fun fromKey(key: String?): NavBarStyle = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}
