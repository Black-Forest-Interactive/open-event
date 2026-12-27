package de.sambalmueslie.openevent.core.module.event.image

import de.sambalmueslie.openevent.config.ImageConfig
import jakarta.inject.Singleton
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.name
import kotlin.io.path.notExists

/**
 * Where an event's banner lives on disk (`<uploadPath>/<eventId>/banner.<ext>`).
 * Kept free of other services, so the event service can tell clients whether a banner exists
 * (they must not request a missing one) without depending on [ImageCrudService].
 */
@Singleton
class BannerFileStorage(private val config: ImageConfig) {

    fun directory(eventId: Long): Path = Paths.get(config.uploadPath, "$eventId")

    fun find(eventId: Long): Path? {
        val directory = directory(eventId)
        if (directory.notExists()) return null
        return Files.list(directory).use { stream ->
            stream.filter { it.fileName.name.contains("banner", true) }.findFirst().orElse(null)
        }
    }

    fun exists(eventId: Long): Boolean = find(eventId) != null
}
