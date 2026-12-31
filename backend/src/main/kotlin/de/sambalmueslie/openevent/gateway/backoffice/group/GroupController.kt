package de.sambalmueslie.openevent.gateway.backoffice.group

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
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

    @Get("/{id}/info")
    fun getInfo(auth: Authentication, id: Long) = service.getInfo(auth, id)

    @Get("/{id}/member")
    fun getMembers(auth: Authentication, id: Long) = service.getMembers(auth, id)

    @Post("/{id}/member/{accountId}")
    fun addMember(auth: Authentication, id: Long, accountId: Long) = service.addMember(auth, id, accountId)

    @Put("/{id}/member/{memberId}/role")
    fun setMemberRole(auth: Authentication, id: Long, memberId: Long, @Body value: PatchRequest<MemberRole>) = service.setMemberRole(auth, id, memberId, value.value)

    @Delete("/{id}/member/{memberId}")
    fun removeMember(auth: Authentication, id: Long, memberId: Long) = service.removeMember(auth, id, memberId)

    @Post("/search")
    fun search(auth: Authentication, @Body request: GroupSearchRequest, pageable: Pageable) = service.search(auth, request, pageable)

    @Post()
    fun create(auth: Authentication, @Body request: GroupChangeRequest) = service.create(auth, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: GroupChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)

    @Get("/area")
    fun getAreas(auth: Authentication, pageable: Pageable) = service.getAreas(auth, pageable)

    @Get("/area/{areaId}")
    fun getArea(auth: Authentication, areaId: Long) = service.getArea(auth, areaId)

    @Post("/area")
    fun createArea(auth: Authentication, @Body request: AreaChangeRequest) = service.createArea(auth, request)

    @Put("/area/{areaId}")
    fun updateArea(auth: Authentication, areaId: Long, @Body request: AreaChangeRequest) = service.updateArea(auth, areaId, request)

    @Delete("/area/{areaId}")
    fun deleteArea(auth: Authentication, areaId: Long) = service.deleteArea(auth, areaId)

    @Get("/property")
    fun getProperties(auth: Authentication, pageable: Pageable) = service.getProperties(auth, pageable)

    @Get("/property/{propertyId}")
    fun getProperty(auth: Authentication, propertyId: Long) = service.getProperty(auth, propertyId)

    @Post("/property")
    fun createProperty(auth: Authentication, @Body request: PropertyChangeRequest) = service.createProperty(auth, request)

    @Put("/property/{propertyId}")
    fun updateProperty(auth: Authentication, propertyId: Long, @Body request: PropertyChangeRequest) = service.updateProperty(auth, propertyId, request)

    @Delete("/property/{propertyId}")
    fun deleteProperty(auth: Authentication, propertyId: Long) = service.deleteProperty(auth, propertyId)

    @Get("/responsibility")
    fun getResponsibilities(auth: Authentication, pageable: Pageable) = service.getResponsibilities(auth, pageable)

    @Get("/responsibility/{responsibilityId}")
    fun getResponsibility(auth: Authentication, responsibilityId: Long) = service.getResponsibility(auth, responsibilityId)

    @Post("/responsibility")
    fun createResponsibility(auth: Authentication, @Body request: ResponsibilityChangeRequest) = service.createResponsibility(auth, request)

    @Put("/responsibility/{responsibilityId}")
    fun updateResponsibility(auth: Authentication, responsibilityId: Long, @Body request: ResponsibilityChangeRequest) = service.updateResponsibility(auth, responsibilityId, request)

    @Delete("/responsibility/{responsibilityId}")
    fun deleteResponsibility(auth: Authentication, responsibilityId: Long) = service.deleteResponsibility(auth, responsibilityId)
}
