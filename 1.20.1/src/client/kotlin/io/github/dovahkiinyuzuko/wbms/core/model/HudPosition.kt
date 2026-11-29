package io.github.dovahkiinyuzuko.wbms.core.model

enum class HudPosition(val cliName: String) {
    TOP_LEFT("top_left"),
    TOP_RIGHT("top_right"),
    BOTTOM_LEFT("bottom_left"),
    BOTTOM_RIGHT("bottom_right"),
    ABOVE_HOTBAR("above_hotbar"),
    OFF("off");

    companion object {
        fun fromCliName(name: String): HudPosition? =
            entries.firstOrNull { it.cliName.equals(name, ignoreCase = true) }
    }
}