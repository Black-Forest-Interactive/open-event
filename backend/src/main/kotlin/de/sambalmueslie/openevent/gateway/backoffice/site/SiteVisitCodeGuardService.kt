package de.sambalmueslie.openevent.gateway.backoffice.site

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.export.PdfRenderer
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.visit.SiteVisitService
import de.sambalmueslie.openevent.core.module.site.visit.api.SiteVisitCode
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.http.MediaType
import io.micronaut.http.server.types.files.StreamedFile
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import org.apache.velocity.tools.generic.EscapeTool

@Singleton
class SiteVisitCodeGuardService(
    private val service: SiteVisitService,
    private val siteService: SiteCrudService,
    private val settingsService: SettingsService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "site.admin"
        private const val TEMPLATE = "templates/site-visit-v1.vm"
        private const val FILE_NAME = "aushang.pdf"
        private const val QR_CODE_SIZE = 1000
    }

    private val logger = audit.getLogger("BACKOFFICE Site Visit Code API")

    fun get(auth: Authentication, id: Long): SiteVisitCodeInfo? =
        auth.checkPermission(PERMISSION_ADMIN) { findCode(id)?.let { (_, code) -> getInfo(code) } }

    fun create(auth: Authentication, id: Long): SiteVisitCodeInfo? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = siteService.get(id) ?: return@checkPermission null
            if (settingsService.getPortalUrl().isBlank()) throw InvalidRequestException("Portal url is not configured")
            logger.traceAction(auth, AuditAction.SITE_VISIT_CODE_CREATED, id.toString()) { getInfo(service.createCode(site)) }
        }

    fun delete(auth: Authentication, id: Long): Site? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = siteService.get(id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_VISIT_CODE_REMOVED, id.toString()) {
                service.deleteCode(site)
                site
            }
        }

    fun getPdf(auth: Authentication, id: Long): StreamedFile? =
        auth.checkPermission(PERMISSION_ADMIN) {
            val (site, code) = findCode(id) ?: return@checkPermission null
            val properties = mapOf("esc" to EscapeTool(), "site" to site.name, "qrCode" to PdfRenderer.createQrCode(getInfo(code).url, QR_CODE_SIZE))
            val pdf = PdfRenderer.render(PdfRenderer.createContent(TEMPLATE, properties))
            StreamedFile(pdf.inputStream(), MediaType.APPLICATION_OCTET_STREAM_TYPE).attach(FILE_NAME)
        }

    private fun findCode(id: Long): Pair<Site, SiteVisitCode>? {
        val site = siteService.get(id) ?: return null
        return service.getCode(site)?.let { Pair(site, it) }
    }

    private fun getInfo(code: SiteVisitCode) = SiteVisitCodeInfo("${settingsService.getPortalUrl().trimEnd('/')}/visit/${code.token}", code.created)
}
