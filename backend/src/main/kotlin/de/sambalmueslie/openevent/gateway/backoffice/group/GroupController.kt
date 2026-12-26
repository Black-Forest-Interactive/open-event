package de.sambalmueslie.openevent.gateway.backoffice.group

import de.sambalmueslie.openevent.core.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.search.api.GroupSearchRequest
import io.micronaut.data.model.Pageable
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/group")
@Tag(name = "BACKOFFICE Group API")
class GroupController(private val service: GroupGuardService) {

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Get()
    fun getAll(auth: Authentication, pageable: Pageable) = service.getAll(auth, pageable)

    @Get("/{id}/member")
    fun getMembers(auth: Authentication, id: Long) = service.getMembers(auth, id)

    @Post("/search")
    fun search(auth: Authentication, @Body request: GroupSearchRequest, pageable: Pageable) = service.search(auth, request, pageable)

    @Post()
    fun create(auth: Authentication, @Body request: GroupChangeRequest) = service.create(auth, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: GroupChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)
}
