package de.sambalmueslie.openevent.core.base.reference.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class ReferenceConverter : DataObjectConverter<Reference, ReferenceData> {
    override fun convert(obj: ReferenceData): Reference {
        return obj.convert()
    }

    override fun convert(objs: List<ReferenceData>): List<Reference> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<ReferenceData>): Page<Reference> {
        return page.map { convert(it) }
    }
}
