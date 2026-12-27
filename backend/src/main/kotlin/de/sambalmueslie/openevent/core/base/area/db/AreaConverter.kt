package de.sambalmueslie.openevent.core.base.area.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.base.area.api.Area
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class AreaConverter : DataObjectConverter<Area, AreaData> {
    override fun convert(obj: AreaData): Area {
        return obj.convert()
    }

    override fun convert(objs: List<AreaData>): List<Area> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<AreaData>): Page<Area> {
        return page.map { convert(it) }
    }
}
