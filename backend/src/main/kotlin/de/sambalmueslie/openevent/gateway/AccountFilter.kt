package de.sambalmueslie.openevent.gateway

import de.sambalmueslie.openevent.core.isEmailVerified
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import io.micronaut.core.order.Ordered
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.annotation.RequestFilter
import io.micronaut.http.annotation.ServerFilter
import io.micronaut.http.filter.ServerFilterPhase
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn
import io.micronaut.security.authentication.Authentication

@ServerFilter("/api/portal/**", "/api/backoffice/**")
class AccountFilter(private val service: AccountCrudService) : Ordered {

    companion object {
        const val EMAIL_NOT_VERIFIED = "EMAIL_NOT_VERIFIED"
        const val ACCOUNT_DISABLED = "ACCOUNT_DISABLED"
    }

    override fun getOrder(): Int = ServerFilterPhase.SECURITY.after()

    @RequestFilter
    @ExecuteOn(TaskExecutors.BLOCKING)
    fun filterRequest(request: HttpRequest<*>): HttpResponse<*>? {
        val auth = request.getUserPrincipal(Authentication::class.java).orElse(null) ?: return null
        if (!auth.isEmailVerified()) return deny(EMAIL_NOT_VERIFIED)
        return if (service.isDisabled(auth)) deny(ACCOUNT_DISABLED) else null
    }

    private fun deny(code: String): HttpResponse<*> = HttpResponse.status<Any>(HttpStatus.FORBIDDEN).body(mapOf("code" to code))
}
