package de.sambalmueslie.openevent.gateway.portal.notice

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.notice.NoticeModule
import de.sambalmueslie.openevent.core.module.notice.api.NoticeChangeRequest
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/notice")
@Tag(name = "APP Notice API")
@RequiresModule(NoticeModule.KEY, SiteModule.KEY)
class NoticeController(private val service: NoticeGuardService) {

    @Get()
    fun getAll(auth: Authentication) = service.getAll(auth)

    @Get("/own")
    fun getOwn(auth: Authentication) = service.getOwn(auth)

    @Get("/access")
    fun getAccess(auth: Authentication) = service.getAccess(auth)

    @Get("/request")
    fun getRequests(auth: Authentication) = service.getRequests(auth)

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Post()
    fun create(auth: Authentication, @Body request: NoticeChangeRequest) = service.create(auth, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: NoticeChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)

    @Put("/{id}/done")
    fun setDone(auth: Authentication, id: Long, @Body request: PatchRequest<Boolean>) = service.setDone(auth, id, request.value)

    @Put("/{id}/confirm")
    fun confirm(auth: Authentication, id: Long) = service.confirm(auth, id)

    @Put("/{id}/reject")
    fun reject(auth: Authentication, id: Long, @Body reason: PatchRequest<String>) = service.reject(auth, id, reason.value)

    @Post("/{id}/message")
    fun sendMessage(auth: Authentication, id: Long, @Body message: PatchRequest<String>) = service.sendMessage(auth, id, message.value)

    @Post("/{id}/report")
    fun report(auth: Authentication, id: Long, @Body reason: PatchRequest<String>) = service.report(auth, id, reason.value)

    @Delete("/{id}/report")
    fun dismissReports(auth: Authentication, id: Long) = service.dismissReports(auth, id)

}
