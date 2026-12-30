package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsAssignmentChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDayChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDayPlanRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroupChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsPollRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsServiceChangeRequest
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag
import java.time.LocalDate

@Controller("/api/portal/kids")
@Tag(name = "APP Kids API")
@RequiresModule(WorshipModule.KEY, GroupModule.KEY)
class KidsController(private val service: KidsGuardService) {
    @Get()
    fun getGroups(auth: Authentication) = service.getGroups(auth)

    @Get("/staffing")
    fun getStaffing(auth: Authentication) = service.getStaffing(auth)

    @Get("/{id}")
    fun getGroup(auth: Authentication, id: Long) = service.getGroup(auth, id)

    @Put("/{id}")
    fun updateGroup(auth: Authentication, id: Long, @Body request: KidsGroupChangeRequest) = service.updateGroup(auth, id, request)

    @Get("/{id}/day")
    fun getDays(auth: Authentication, id: Long, @QueryValue from: LocalDate?) = service.getDays(auth, id, from)

    @Post("/{id}/day")
    fun planDays(auth: Authentication, id: Long, @Body request: KidsDayPlanRequest) = service.planDays(auth, id, request)

    @Get("/{id}/day/{dayId}")
    fun getDay(auth: Authentication, id: Long, dayId: Long) = service.getDay(auth, id, dayId)

    @Put("/{id}/day/{dayId}")
    fun updateDay(auth: Authentication, id: Long, dayId: Long, @Body request: KidsDayChangeRequest) = service.updateDay(auth, id, dayId, request)

    @Put("/{id}/day/{dayId}/canceled")
    fun setCanceled(auth: Authentication, id: Long, dayId: Long, @Body value: PatchRequest<Boolean>) = service.setCanceled(auth, id, dayId, value.value)

    @Delete("/{id}/day/{dayId}")
    fun deleteDay(auth: Authentication, id: Long, dayId: Long) = service.deleteDay(auth, id, dayId)

    @Post("/{id}/day/{dayId}/service")
    fun addService(auth: Authentication, id: Long, dayId: Long, @Body request: KidsServiceChangeRequest) = service.addService(auth, id, dayId, request)

    @Put("/{id}/day/{dayId}/service/{appointmentId}")
    fun updateService(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, @Body request: KidsServiceChangeRequest) = service.updateService(auth, id, dayId, appointmentId, request)

    @Delete("/{id}/day/{dayId}/service/{appointmentId}")
    fun cancelService(auth: Authentication, id: Long, dayId: Long, appointmentId: Long) = service.cancelService(auth, id, dayId, appointmentId)

    @Put("/{id}/day/{dayId}/service/{appointmentId}/children")
    fun setChildren(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, @Body value: PatchRequest<Int?>) = service.setChildren(auth, id, dayId, appointmentId, value.value)

    @Get("/{id}/day/{dayId}/service/{appointmentId}/candidate")
    fun getCandidates(auth: Authentication, id: Long, dayId: Long, appointmentId: Long) = service.getCandidates(auth, id, dayId, appointmentId)

    @Post("/{id}/day/{dayId}/service/{appointmentId}/assignment")
    fun addAssignment(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, @Body request: KidsAssignmentChangeRequest) = service.addAssignment(auth, id, dayId, appointmentId, request)

    @Delete("/{id}/day/{dayId}/service/{appointmentId}/assignment/{assignmentId}")
    fun removeAssignment(auth: Authentication, id: Long, dayId: Long, appointmentId: Long, assignmentId: Long) = service.removeAssignment(auth, id, dayId, appointmentId, assignmentId)

    @Post("/{id}/assignment/notification")
    fun notifyAssigned(auth: Authentication, id: Long) = service.notifyAssigned(auth, id)

    @Get("/{id}/poll")
    fun getPoll(auth: Authentication, id: Long) = service.getPoll(auth, id)

    @Post("/{id}/poll")
    fun startPoll(auth: Authentication, id: Long, @Body request: KidsPollRequest) = service.startPoll(auth, id, request)

    @Post("/{id}/poll/reminder")
    fun askOpen(auth: Authentication, id: Long) = service.askOpen(auth, id)

    @Post("/{id}/day/{dayId}/reference")
    fun addReference(auth: Authentication, id: Long, dayId: Long, @Body request: ReferenceChangeRequest) = service.addReference(auth, id, dayId, request)

    @Put("/{id}/day/{dayId}/reference")
    fun sortReferences(auth: Authentication, id: Long, dayId: Long, @Body referenceIds: List<Long>) = service.sortReferences(auth, id, dayId, referenceIds)

    @Put("/{id}/day/{dayId}/reference/{referenceId}")
    fun updateReference(auth: Authentication, id: Long, dayId: Long, referenceId: Long, @Body request: ReferenceChangeRequest) = service.updateReference(auth, id, dayId, referenceId, request)

    @Delete("/{id}/day/{dayId}/reference/{referenceId}")
    fun removeReference(auth: Authentication, id: Long, dayId: Long, referenceId: Long) = service.removeReference(auth, id, dayId, referenceId)
}
