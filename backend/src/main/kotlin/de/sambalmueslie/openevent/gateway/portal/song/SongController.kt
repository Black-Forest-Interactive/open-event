package de.sambalmueslie.openevent.gateway.portal.song

import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.song.api.SongChangeRequest
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag
import java.time.LocalDate

@Controller("/api/portal/song")
@Tag(name = "APP Song API")
@RequiresModule(WorshipModule.KEY, SiteModule.KEY)
class SongController(private val service: SongGuardService) {

    @Get()
    fun getAll(auth: Authentication) = service.getAll(auth)

    @Get("/site")
    fun getSites(auth: Authentication) = service.getSites(auth)

    @Post("/site/{siteId}/folder")
    fun addFolder(auth: Authentication, siteId: Long, @Body request: ReferenceChangeRequest) = service.addFolder(auth, siteId, request)

    @Put("/site/{siteId}/folder")
    fun sortFolders(auth: Authentication, siteId: Long, @Body referenceIds: List<Long>) = service.sortFolders(auth, siteId, referenceIds)

    @Put("/site/{siteId}/folder/{referenceId}")
    fun updateFolder(auth: Authentication, siteId: Long, referenceId: Long, @Body request: ReferenceChangeRequest) = service.updateFolder(auth, siteId, referenceId, request)

    @Delete("/site/{siteId}/folder/{referenceId}")
    fun removeFolder(auth: Authentication, siteId: Long, referenceId: Long) = service.removeFolder(auth, siteId, referenceId)

    @Get("/usage")
    fun getUsage(auth: Authentication, @QueryValue from: LocalDate) = service.getUsage(auth, from)

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Post("/site/{siteId}")
    fun create(auth: Authentication, siteId: Long, @Body request: SongChangeRequest) = service.create(auth, siteId, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: SongChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)

    @Post("/{id}/reference")
    fun addReference(auth: Authentication, id: Long, @Body request: ReferenceChangeRequest) = service.addReference(auth, id, request)

    @Put("/{id}/reference")
    fun sortReferences(auth: Authentication, id: Long, @Body referenceIds: List<Long>) = service.sortReferences(auth, id, referenceIds)

    @Put("/{id}/reference/{referenceId}")
    fun updateReference(auth: Authentication, id: Long, referenceId: Long, @Body request: ReferenceChangeRequest) = service.updateReference(auth, id, referenceId, request)

    @Delete("/{id}/reference/{referenceId}")
    fun removeReference(auth: Authentication, id: Long, referenceId: Long) = service.removeReference(auth, id, referenceId)
}
