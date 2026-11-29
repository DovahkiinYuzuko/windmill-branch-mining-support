package io.github.dovahkiinyuzuko.wbms.core.storage

import io.github.dovahkiinyuzuko.wbms.core.model.HudPosition
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

class ClientSettingsRepository {
    var hudPosition: HudPosition = HudPosition.TOP_LEFT
        private set

    private var settingsFile: Path? = null

    fun load(file: Path) {
        settingsFile = file
        if (!Files.exists(file)) return
        val content = Files.readString(file, StandardCharsets.UTF_8)
        val match = Regex("\"hudPosition\"\\s*:\\s*\"([A-Z_]+)\"").find(content)
        val parsed = match?.groupValues?.get(1)?.let {
            runCatching { HudPosition.valueOf(it) }.getOrNull()
        }
        if (parsed != null) {
            hudPosition = parsed
        }
    }

    fun updateHudPosition(position: HudPosition) {
        hudPosition = position
        save()
    }

    private fun save() {
        val file = settingsFile ?: return
        file.parent?.let { Files.createDirectories(it) }
        val json = """
            {
              "hudPosition": "${hudPosition.name}"
            }
        """.trimIndent() + "\n"
        Files.writeString(file, json, StandardCharsets.UTF_8)
    }
}