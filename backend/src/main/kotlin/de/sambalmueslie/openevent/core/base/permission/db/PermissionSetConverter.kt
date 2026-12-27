package de.sambalmueslie.openevent.core.base.permission.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class PermissionSetConverter : DataObjectConverter<PermissionSet, PermissionSetData> {
    override fun convert(obj: PermissionSetData): PermissionSet {
        return obj.convert()
    }

    override fun convert(objs: List<PermissionSetData>): List<PermissionSet> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<PermissionSetData>): Page<PermissionSet> {
        return page.map { convert(it) }
    }
}
