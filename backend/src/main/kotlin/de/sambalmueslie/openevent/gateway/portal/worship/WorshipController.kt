package de.sambalmueslie.openevent.gateway.portal.worship

import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipChangeRequest
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipSettings
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItemChangeRequest
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.core.annotation.Nullable
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Delete
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Post
import io.micronaut.http.annotation.Produces
import io.micronaut.http.annotation.Put
import io.micronaut.http.annotation.QueryValue
import io.micronaut.http.server.types.files.StreamedFile
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag
import java.time.LocalDate

@Controller("/api/portal/service")
@Tag(name = "APP Worship API")
@RequiresModule(WorshipModule.KEY, SiteModule.KEY)
class WorshipController(private val service: WorshipGuardService) {

    @Get()
    fun getAll(auth: Authentication, @Nullable @QueryValue from: LocalDate?) = service.getAll(auth, from)

    @Get("/site")
    fun getSites(auth: Authentication) = service.getSites(auth)

    @Get("/site/{siteId}/account")
    fun getAccounts(auth: Authentication, siteId: Long) = service.getAccounts(auth, siteId)

    @Get("/site/{siteId}/settings")
    fun getSettings(auth: Authentication, siteId: Long) = service.getSettings(auth, siteId)

    @Put("/site/{siteId}/settings")
    fun updateSettings(auth: Authentication, siteId: Long, @Body request: WorshipSettings) = service.updateSettings(auth, siteId, request)

    @Post("/site/{siteId}")
    fun create(auth: Authentication, siteId: Long, @Body request: WorshipChangeRequest) = service.create(auth, siteId, request)

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: WorshipChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun cancel(auth: Authentication, id: Long) = service.cancel(auth, id)

    @Post("/{id}/mail")
    fun send(auth: Authentication, id: Long) = service.send(auth, id)

    @Get("/{id}/excel")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    fun export(auth: Authentication, id: Long): StreamedFile? = service.export(auth, id)

    @Get("/{id}/pdf")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    fun exportPdf(auth: Authentication, id: Long): StreamedFile? = service.exportPdf(auth, id)

    @Post("/{id}/item")
    fun addItem(auth: Authentication, id: Long, @Body request: ProgramItemChangeRequest) = service.addItem(auth, id, request)

    @Put("/{id}/item")
    fun sortItems(auth: Authentication, id: Long, @Body itemIds: List<Long>) = service.sortItems(auth, id, itemIds)

    @Put("/{id}/item/{itemId}")
    fun updateItem(auth: Authentication, id: Long, itemId: Long, @Body request: ProgramItemChangeRequest) = service.updateItem(auth, id, itemId, request)

    @Delete("/{id}/item/{itemId}")
    fun removeItem(auth: Authentication, id: Long, itemId: Long) = service.removeItem(auth, id, itemId)
}
