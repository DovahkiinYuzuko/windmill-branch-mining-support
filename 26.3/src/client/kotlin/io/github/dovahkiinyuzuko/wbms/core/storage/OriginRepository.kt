package io.github.dovahkiinyuzuko.wbms.core.storage

import io.github.dovahkiinyuzuko.wbms.core.model.MiningOrigin
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

class OriginRepository {
    private val origins = LinkedHashMap<String, MiningOrigin>()
    private var storageFile: Path? = null

    fun load(file: Path) {
        storageFile = file
        origins.clear()
        if (!Files.exists(file)) return
        val content = Files.readString(file, StandardCharsets.UTF_8)
        for (origin in OriginJsonCodec.decode(content)) {
            origins[origin.id] = origin
        }
    }

    fun clearSession() {
        origins.clear()
        storageFile = null
    }

    fun addOrReplace(origin: MiningOrigin) {
        origins[origin.id] = origin
        save()
    }

    fun addIfAbsent(origin: MiningOrigin): Boolean {
        if (origins.containsKey(origin.id)) return false
        origins[origin.id] = origin
        save()
        return true
    }

    fun remove(id: String): Boolean {
        val removed = origins.remove(id) != null
        if (removed) save()
        return removed
    }

    fun toggle(id: String): MiningOrigin? {
        val current = origins[id] ?: return null
        val updated = current.copy(visible = !current.visible)
        origins[id] = updated
        save()
        return updated
    }

    fun get(id: String): MiningOrigin? = origins[id]

    fun listAll(): List<MiningOrigin> = origins.values.toList()

    fun listVisibleInDimension(dimension: String): List<MiningOrigin> =
        origins.values.filter { it.visible && it.dimension == dimension }

    private fun save() {
        val file = storageFile ?: return
        file.parent?.let { Files.createDirectories(it) }
        Files.writeString(file, OriginJsonCodec.encode(origins.values.toList()), StandardCharsets.UTF_8)
    }
}