package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.module.group.GroupChangeListener
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.context.annotation.Context

@Context
class KidsGroupHandler(
    groupService: GroupCrudService,
    private val dayService: KidsDayService,
) : GroupChangeListener {

    init {
        groupService.register(this)
    }

    override fun handleDeleting(actor: Account, group: Group) = dayService.deleteReferences(actor, group)
}
