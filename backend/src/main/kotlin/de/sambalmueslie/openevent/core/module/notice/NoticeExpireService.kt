package de.sambalmueslie.openevent.core.module.notice

import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton

@Singleton
class NoticeExpireService(
    private val service: NoticeService,
    private val accountService: AccountCrudService,
    private val moduleService: ModuleService,
) {

    @Scheduled(cron = "0 5 * * * ?")
    fun expireNotices() {
        if (!moduleService.isEnabled(NoticeModule.KEY)) return
        service.expireOverdue(accountService.getSystemAccount())
    }

}
