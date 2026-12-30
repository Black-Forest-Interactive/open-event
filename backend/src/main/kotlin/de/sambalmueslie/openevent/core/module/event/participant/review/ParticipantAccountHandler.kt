package de.sambalmueslie.openevent.core.module.event.participant.review

import de.sambalmueslie.openevent.core.platform.account.AccountChangeListener
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.context.annotation.Context

@Context
class ParticipantAccountHandler(
    accountService: AccountCrudService,
    private val service: ParticipantReviewService,
) : AccountChangeListener {

    init {
        accountService.register(this)
    }

    override fun handleUpdated(actor: Account, obj: Account) {
        if (obj.confirmed != null) service.acceptOpen(actor, obj)
    }
}
