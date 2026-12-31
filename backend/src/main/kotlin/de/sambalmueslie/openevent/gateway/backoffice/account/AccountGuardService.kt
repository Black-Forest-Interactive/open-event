package de.sambalmueslie.openevent.gateway.backoffice.account

import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.base.address.api.AddressChangeRequest
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventChangeRequest
import de.sambalmueslie.openevent.core.module.event.location.LocationImportService
import de.sambalmueslie.openevent.core.module.event.participant.review.ParticipantReviewService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.visit.SiteVisitService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.*
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.core.platform.search.account.AccountSearchOperator
import de.sambalmueslie.openevent.core.platform.search.api.AccountSearchRequest
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import de.sambalmueslie.openevent.infrastructure.keycloak.KeycloakService
import io.micronaut.data.exceptions.DataAccessException
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton
class AccountGuardService(
    private val service: AccountCrudService,
    private val addressCrudService: AddressCrudService,
    private val locationImportService: LocationImportService,
    private val eventCrudService: EventCrudService,
    private val searchOperator: AccountSearchOperator,
    private val memberService: MemberCrudService,
    private val participantReviewService: ParticipantReviewService,
    private val keycloakService: KeycloakService,
    private val groupService: GroupCrudService,
    private val siteService: SiteCrudService,
    private val siteVisitService: SiteVisitService,
    audit: AuditService,
) {
    companion object {
        private val log = LoggerFactory.getLogger(AccountGuardService::class.java)
        private const val PERMISSION_READ = "account.read"
        private const val PERMISSION_WRITE = "account.write"
        private const val PERMISSION_ADMIN = "account.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Account API")

    fun validate(auth: Authentication, lang: String) = auth.checkPermission(PERMISSION_ADMIN) { service.validate(auth, lang) }

    fun get(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id) }

    fun getProfile(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = service.get(id) ?: return@checkPermission null
            service.getProfile(account)
        }

    fun getPreferences(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = service.get(id) ?: return@checkPermission null
            service.getPreferences(account)
        }

    fun getAddress(auth: Authentication, id: Long, pageable: Pageable): Page<Address>? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = service.get(id) ?: return@checkPermission null
            addressCrudService.getAllForAccount(account, pageable)
        }

    fun createAddress(auth: Authentication, id: Long, request: AddressChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = service.get(id) ?: return@checkPermission null
            logger.traceCreate(auth, request) {
                addressCrudService.create(account, account, request)
            }
        }

    fun importLocations(auth: Authentication, id: Long): Page<Address> =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = service.get(id) ?: return@checkPermission Page.empty()
            locationImportService.importLocations(account)
        }

    fun getEvent(auth: Authentication, id: Long, pageable: Pageable): Page<Event>? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = service.get(id) ?: return@checkPermission null
            eventCrudService.getOwned(account, pageable)
        }

    fun createEvent(auth: Authentication, id: Long, request: EventChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val account = service.get(id) ?: return@checkPermission null
            logger.traceCreate(auth, request) {
                eventCrudService.create(account, request)
            }
        }

    fun search(auth: Authentication, request: AccountSearchRequest, pageable: Pageable) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val system = service.getSystemAccount()
            searchOperator.search(system, request, pageable)
        }

    fun getByStatus(auth: Authentication, status: AccountStatus, search: String, pageable: Pageable): Page<AccountReviewInfo> =
        auth.checkPermission(PERMISSION_ADMIN) { service.getByStatus(status, search, Pageable.from(pageable.number, pageable.size.coerceIn(1, 100))).map { getReviewInfo(it) } }

    fun getReview(auth: Authentication, id: Long): AccountReviewInfo? =
        auth.checkPermission(PERMISSION_ADMIN) { service.get(id)?.let { getReviewInfo(it) } }

    fun confirm(auth: Authentication, ids: Set<Long>): Int =
        auth.checkPermission(PERMISSION_ADMIN) {
            val actor = service.find(auth)
            val accounts = service.getByIds(ids).filter { !it.serviceAccount && it.confirmed == null }
            accounts.mapNotNull { account -> logger.traceAction(auth, AuditAction.ACCOUNT_CONFIRMED, account.id.toString()) { service.confirm(actor, account.id) } }.size
        }

    fun disable(auth: Authentication, id: Long, request: AccountDisableRequest): AccountReviewInfo? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val actor = service.find(auth)
            val account = service.get(id) ?: return@checkPermission null
            if (account.serviceAccount || account.id == actor.id) throw InvalidRequestException("Account $id cannot be disabled")
            logger.traceAction(auth, AuditAction.ACCOUNT_DISABLED, id.toString(), request.reason) { service.disable(actor, id, request) }?.also { syncEnabled(it, false) }?.let { getReviewInfo(it) }
        }

    fun enable(auth: Authentication, id: Long): AccountReviewInfo? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val actor = service.find(auth)
            logger.traceAction(auth, AuditAction.ACCOUNT_ENABLED, id.toString()) { service.enable(actor, id) }?.also { syncEnabled(it, true) }?.let { getReviewInfo(it) }
        }

    private fun syncEnabled(account: Account, value: Boolean) {
        val externalId = account.externalId?.takeIf { keycloakService.isEnabled() } ?: return
        try {
            keycloakService.setEnabled(externalId, value)
        } catch (e: InvalidRequestException) {
            log.error("[${account.id}] cannot change enabled state in Keycloak", e)
        }
    }

    private fun getReviewInfo(account: Account): AccountReviewInfo {
        val groupIds = memberService.getByAccount(account).filter { it.status == MemberStatus.ACTIVE }.map { it.groupId }.toSet()
        val confirmedBy = account.confirmedBy?.let { service.get(it) }?.let { service.getInfo(it).getTitle() }
        return AccountReviewInfo(
            service.getInfo(account),
            account.status,
            account.registrationDate,
            account.lastLoginDate,
            account.externalId == null,
            groupService.getByIds(groupIds).map { it.title }.sorted(),
            participantReviewService.getKnownBy(account).map { it.getTitle() }.sorted(),
            siteVisitService.getVisits(account).mapNotNull { visit -> siteService.get(visit.siteId)?.let { AccountReviewVisitInfo(it.name, visit.visited) } },
            account.confirmed,
            confirmedBy,
            service.getDisabledInfo(account.id)?.let { getDisabledInfo(it) },
        )
    }

    private fun getDisabledInfo(info: AccountDisabledInfo): AccountReviewDisabledInfo {
        val actor = info.actorId?.let { service.get(it) }?.let { service.getInfo(it).getTitle() }
        return AccountReviewDisabledInfo(info.timestamp, actor, info.reason, info.note)
    }

    fun create(auth: Authentication, request: AccountChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceCreate(auth, request) { service.create(service.find(auth), request) }
        }

    fun update(auth: Authentication, id: Long, request: AccountChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceUpdate(auth, request) { service.update(service.find(auth), id, request) }
        }

    fun delete(auth: Authentication, id: Long): Account? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val actor = service.find(auth)
            val account = service.get(id) ?: return@checkPermission null
            if (account.serviceAccount || account.id == actor.id) throw InvalidRequestException("Account $id cannot be deleted")
            try {
                logger.traceDelete(auth) { service.delete(actor, id) }
            } catch (e: DataAccessException) {
                log.info("[$id] account is still in use")
                throw InvalidRequestException("Account $id is still in use")
            }
        }

    fun setup(auth: Authentication, request: AccountSetupRequest) =
        auth.checkPermission(PERMISSION_ADMIN) { service.setup(service.find(auth), request) }

    fun updateSetup(auth: Authentication, id: Long, request: AccountSetupRequest) =
        auth.checkPermission(PERMISSION_ADMIN) { service.update(service.find(auth), id, request) }
}
