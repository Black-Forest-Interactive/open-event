package de.sambalmueslie.openevent.core.module.site.room.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class RoomConverter : DataObjectConverter<Room, RoomData> {
    override fun convert(obj: RoomData): Room {
        return obj.convert()
    }

    override fun convert(objs: List<RoomData>): List<Room> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<RoomData>): Page<Room> {
        return page.map { convert(it) }
    }
}
