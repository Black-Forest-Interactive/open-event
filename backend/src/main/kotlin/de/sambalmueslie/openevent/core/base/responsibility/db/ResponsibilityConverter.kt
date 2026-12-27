package de.sambalmueslie.openevent.core.base.responsibility.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class ResponsibilityConverter : DataObjectConverter<Responsibility, ResponsibilityData> {
    override fun convert(obj: ResponsibilityData): Responsibility {
        return obj.convert()
    }

    override fun convert(objs: List<ResponsibilityData>): List<Responsibility> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<ResponsibilityData>): Page<Responsibility> {
        return page.map { convert(it) }
    }
}
