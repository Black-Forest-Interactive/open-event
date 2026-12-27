package de.sambalmueslie.openevent.core.platform.account.db


import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.common.SimpleDataObjectConverter
import de.sambalmueslie.openevent.common.findByIdOrNull
import de.sambalmueslie.openevent.core.platform.account.PreferencesStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.Preferences
import de.sambalmueslie.openevent.core.platform.account.api.PreferencesChangeRequest
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class PreferencesStorageService(
    private val repository: PreferencesRepository,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Preferences, PreferencesChangeRequest, PreferencesData>(
    repository,
    SimpleDataObjectConverter(),
    cacheService,
    Preferences::class,
    logger
), PreferencesStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(PreferencesStorageService::class.java)
        private const val ACCOUNT_REFERENCE = "account"
    }

    override fun create(request: PreferencesChangeRequest, account: Account): Preferences {
        return create(request, mapOf(Pair(ACCOUNT_REFERENCE, account)))
    }

    override fun createData(request: PreferencesChangeRequest, properties: Map<String, Any>): PreferencesData {
        val account = properties[ACCOUNT_REFERENCE] as? Account ?: throw InvalidRequestException("Cannot find account")
        return PreferencesData.create(account, request, timeProvider.now())
    }

    override fun updateData(data: PreferencesData, request: PreferencesChangeRequest): PreferencesData {
        return data.update(request, timeProvider.now())
    }

    override fun findByAccount(account: Account): Preferences? {
        return repository.findByIdOrNull(account.id)?.convert()
    }

    override fun findByEmailNotificationsEnabled(pageable: Pageable): Page<Preferences> {
        return repository.findAllByEmailNotificationsEnabled(pageable).map { it.convert() }
    }

}
