package de.sambalmueslie.openevent.core.platform.account


import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.*
import de.sambalmueslie.openevent.core.platform.account.api.*
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class AccountCrudService(
    private val storage: AccountStorage,
    private val profileService: ProfileCrudService,
    private val preferencesService: PreferencesCrudService,
) : BaseCrudService<Long, Account, AccountChangeRequest, AccountChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(AccountCrudService::class.java)
        private const val SYSTEM_ACCOUNT = "system-account"
    }

    fun findByExternalId(externalId: String): Account? {
        return storage.findByExternalId(externalId)
    }

    fun findByName(name: String, pageable: Pageable): Page<Account> {
        return storage.findByName(name, pageable)
    }

    fun findByEmail(email: String): Account? {
        return storage.findByEmail(email)
    }

    fun getById(id: Long): Account? {
        return storage.get(id)
    }

    fun validate(auth: Authentication, lang: String): AccountValidationResult {
        var account = findExistingAccount(auth)
        var created = false
        if (account == null) {
            account = createNewAccount(auth, lang)
            created = true
        } else {
            storage.updateLastLoginDate(account)
        }
        var profile = profileService.getForAccount(account) ?: createNewProfile(auth, account, lang)
        if (profile.email.isNullOrBlank() && getAvailableEmail(auth) != null) {
            profile = syncEmail(profile, auth)
        }
        val info = AccountInfo.create(account, profile)
        return AccountValidationResult(created, account, profile, info)
    }

    private fun syncEmail(profile: Profile, auth: Authentication): Profile {
        val request = ProfileChangeRequest(
            auth.getEmail(), profile.phone, profile.mobile,
            profile.firstName, profile.lastName,
            profile.dateOfBirth, profile.gender, profile.profilePicture, profile.website,
            profile.language
        )
        return profileService.update(getSystemAccount(), profile.id, request)
    }

    private fun findExistingAccount(auth: Authentication) = get(auth)

    /** the email of the token, but only if it is verified and not already used by another account */
    private fun getAvailableEmail(auth: Authentication): String? {
        val email = auth.getEmail()
        if (email.isBlank() || !auth.isEmailVerified()) return null
        return if (storage.findByEmail(email) == null) email else null
    }

    private fun createNewAccount(auth: Authentication, lang: String): Account {
        val account = create(getSystemAccount(), AccountChangeRequest(auth.getUsername(), "", auth.getExternalId()))
        createNewProfile(auth, account, lang)
        return account
    }


    private fun createNewProfile(auth: Authentication, account: Account, lang: String): Profile {
        val profileRequest = ProfileChangeRequest(
            getAvailableEmail(auth),
            null, null,
            auth.getFirstName(),
            auth.getLastName(),
            null, null, null, null, lang
        )
        return profileService.merge(getSystemAccount(), account, profileRequest)
    }

    override fun create(actor: Account, request: AccountChangeRequest, properties: Map<String, Any>): Account {
        val account = super.create(actor, request, properties)
        profileService.handleAccountCreated(actor, account)
        preferencesService.handleAccountCreated(actor, account)
        return account
    }

    override fun isValid(request: AccountChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
    }

    fun get(auth: Authentication): Account? {
        var account = findByExternalId(auth.getExternalId())
        if (account != null) return account

        // link an existing account without login (e.g. external participant) by email - only for a verified email
        // and never an account that already belongs to another login
        val email = auth.getEmail()
        if (email.isBlank() || !auth.isEmailVerified()) return null
        account = storage.findByEmail(email) ?: return null
        if (account.externalId != null) {
            logger.warn("[${account.id}] refuse to link account by email, cause it is already linked to another login")
            return null
        }
        return storage.setExternalId(account.id, PatchRequest(auth.getExternalId()))
    }

    fun find(auth: Authentication): Account {
        val result = get(auth)
        require(result != null) { "Cannot find account for user" }
        return result
    }

    fun getSystemAccount(): Account {
        val existing = storage.findByExternalId(SYSTEM_ACCOUNT)
        if (existing != null) return existing

        val request = AccountChangeRequest(
            "system", "system",
            SYSTEM_ACCOUNT
        )
        return storage.createServiceAccount(request)
    }

    fun getProfile(account: Account): Profile? {
        return profileService.get(account.id)
    }

    fun getPreferences(account: Account): Preferences? {
        return preferencesService.get(account.id)
    }

    fun getInfos(pageable: Pageable): Page<AccountInfo> {
        return storage.getInfos(pageable)
    }

    fun getInfo(account: Account): AccountInfo {
        return storage.getInfo(account)
    }

    fun setup(actor: Account, request: AccountSetupRequest): AccountInfo {
        val existing = findExisting(request)
        if (existing != null) return update(actor, existing, request)

        val account = storage.create(request.account, emptyMap())
        val profile = profileService.create(actor, account, request.profile)
        preferencesService.handleAccountCreated(actor, account)

        notifyCreated(actor, account)

        return AccountInfo.create(account, profile)
    }

    private fun findExisting(request: AccountSetupRequest): Account? {
        if (!request.profile.email.isNullOrBlank()) return storage.findByEmail(request.profile.email)
        // TODO check that a little more in detail
        return null
    }

    fun update(actor: Account, id: Long, request: AccountSetupRequest): AccountInfo {
        val existing = storage.get(id) ?: return setup(actor, request)

        return update(actor, existing, request)
    }

    private fun update(actor: Account, account: Account, request: AccountSetupRequest): AccountInfo {
        val result = storage.update(account.id, request.account)
        val profile = profileService.update(actor, account.id, request.profile)

        notifyUpdated(actor, result)

        return AccountInfo.create(result, profile)
    }

    override fun delete(actor: Account, id: Long): Account? {
        val data = storage.get(id) ?: return null
        val profile = profileService.getForAccount(data)
        profile?.let { profileService.delete(actor, it.id) }

        val preferences = preferencesService.getForAccount(data)
        preferences?.let { preferencesService.delete(actor, it.id) }

        return super.delete(actor, id)
    }


}
