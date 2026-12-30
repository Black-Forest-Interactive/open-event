package de.sambalmueslie.openevent.core.module.site.visit

import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.site.visit.api.SiteVisit
import de.sambalmueslie.openevent.core.module.site.visit.api.SiteVisitCode
import de.sambalmueslie.openevent.core.module.site.visit.db.SiteVisitCodeData
import de.sambalmueslie.openevent.core.module.site.visit.db.SiteVisitCodeRepository
import de.sambalmueslie.openevent.core.module.site.visit.db.SiteVisitData
import de.sambalmueslie.openevent.core.module.site.visit.db.SiteVisitRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import java.util.UUID

@Singleton
class SiteVisitService(
    private val codeRepository: SiteVisitCodeRepository,
    private val repository: SiteVisitRepository,
    private val siteService: SiteCrudService,
    private val timeProvider: TimeProvider,
) {

    fun getCode(site: Site): SiteVisitCode? {
        return codeRepository.findBySiteId(site.id)?.convert()
    }

    fun createCode(site: Site): SiteVisitCode {
        val data = SiteVisitCodeData(site.id, UUID.randomUUID().toString(), timeProvider.now())
        val result = if (codeRepository.findBySiteId(site.id) == null) codeRepository.save(data) else codeRepository.update(data)
        return result.convert()
    }

    fun deleteCode(site: Site) {
        codeRepository.deleteBySiteId(site.id)
    }

    fun visit(account: Account, token: String): Site? {
        val code = codeRepository.findByToken(token) ?: return null
        val site = siteService.get(code.siteId)?.takeIf { it.status == SiteStatus.ACTIVE } ?: return null
        if (account.confirmed == null) save(account, site)
        return site
    }

    fun getVisits(account: Account): List<SiteVisit> {
        return repository.findByAccountIdOrderByVisitedDesc(account.id).map { it.convert() }
    }

    private fun save(account: Account, site: Site) {
        val now = timeProvider.now()
        val existing = repository.findBySiteIdAndAccountId(site.id, account.id)
        if (existing == null) repository.save(SiteVisitData(0, site.id, account.id, now)) else repository.update(existing.copy(visited = now))
    }
}
