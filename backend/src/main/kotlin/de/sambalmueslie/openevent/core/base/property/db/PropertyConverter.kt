package de.sambalmueslie.openevent.core.base.property.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.base.property.api.Property
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class PropertyConverter : DataObjectConverter<Property, PropertyData> {
    override fun convert(obj: PropertyData): Property {
        return obj.convert()
    }

    override fun convert(objs: List<PropertyData>): List<Property> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<PropertyData>): Page<Property> {
        return page.map { convert(it) }
    }
}
