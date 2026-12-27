package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.group.api.Group
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class GroupConverter : DataObjectConverter<Group, GroupData> {
    override fun convert(obj: GroupData): Group {
        return obj.convert()
    }

    override fun convert(objs: List<GroupData>): List<Group> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<GroupData>): Page<Group> {
        return page.map { convert(it) }
    }
}
