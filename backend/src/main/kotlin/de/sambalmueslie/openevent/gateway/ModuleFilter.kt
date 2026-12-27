package de.sambalmueslie.openevent.gateway

import de.sambalmueslie.openevent.core.platform.module.ModuleService
import io.micronaut.core.order.Ordered
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.RequestFilter
import io.micronaut.http.annotation.ServerFilter
import io.micronaut.http.filter.ServerFilterPhase
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn
import io.micronaut.web.router.RouteAttributes

@ServerFilter("/api/**")
class ModuleFilter(private val service: ModuleService) : Ordered {

    override fun getOrder(): Int = ServerFilterPhase.SECURITY.after()

    @RequestFilter
    @ExecuteOn(TaskExecutors.BLOCKING)
    fun filterRequest(request: HttpRequest<*>): HttpResponse<*>? {
        val route = RouteAttributes.getRouteMatch(request).orElse(null) ?: return null
        val modules = route.annotationMetadata.stringValues(RequiresModule::class.java)
        return if (modules.all { service.isEnabled(it) }) null else HttpResponse.notFound<Any>()
    }
}
