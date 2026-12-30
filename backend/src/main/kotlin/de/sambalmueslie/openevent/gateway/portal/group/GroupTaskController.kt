package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.task.api.GroupTask
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Put
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/portal/group/{id}/task")
@Tag(name = "APP Group Task API")
@RequiresModule(GroupModule.KEY)
class GroupTaskController(private val service: GroupTaskGuardService) {

    @Get()
    fun getTasks(auth: Authentication, id: Long) = service.getTasks(auth, id)

    @Put()
    fun setTasks(auth: Authentication, id: Long, @Body tasks: List<GroupTask>) = service.setTasks(auth, id, tasks)
}
