package io.github.dovahkiinyuzuko.wbms.client

import io.github.dovahkiinyuzuko.wbms.core.storage.ClientSettingsRepository
import io.github.dovahkiinyuzuko.wbms.core.storage.OriginRepository
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.world.level.storage.LevelResource
import java.nio.file.Path

object WbmsClientState {
    val repository = OriginRepository()
    val settings = ClientSettingsRepository()

    fun register() {
        val baseDir = FabricLoader.getInstance().configDir.resolve("wbms")
        settings.load(baseDir.resolve("settings.json"))

        ClientPlayConnectionEvents.JOIN.register { _, _, client ->
            repository.load(resolveStoragePath(baseDir, client))
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            repository.clearSession()
        }
    }

    private fun resolveStoragePath(baseDir: Path, client: Minecraft): Path {
        val fileKey = when {
            client.isLocalServer -> {
                val worldDirName = client.singleplayerServer
                    ?.getWorldPath(LevelResource.ROOT)
                    ?.normalize()
                    ?.fileName
                    ?.toString()
                    ?: "unknown_world"
                "sp_${sanitize(worldDirName)}"
            }
            client.currentServer != null -> {
                val ip = client.currentServer?.ip ?: "unknown_server"
                "mp_${sanitize(ip)}"
            }
            else -> "default"
        }
        return baseDir.resolve("$fileKey.json")
    }

    private fun sanitize(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}
