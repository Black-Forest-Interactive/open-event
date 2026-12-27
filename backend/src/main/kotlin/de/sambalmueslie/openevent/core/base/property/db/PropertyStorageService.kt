package de.sambalmueslie.openevent.core.base.property.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.property.api.Property
import de.sambalmueslie.openevent.core.base.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class PropertyStorageService(
    repository: PropertyRepository,
    converter: PropertyConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Property, PropertyChangeRequest, PropertyData>(repository, converter, cacheService, Property::class, logger), PropertyStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(PropertyStorageService::class.java)
    }

    override fun createData(request: PropertyChangeRequest, properties: Map<String, Any>): PropertyData {
        return PropertyData.create(request, timeProvider.now())
    }

    override fun updateData(data: PropertyData, request: PropertyChangeRequest): PropertyData {
        return data.update(request, timeProvider.now())
    }
}
