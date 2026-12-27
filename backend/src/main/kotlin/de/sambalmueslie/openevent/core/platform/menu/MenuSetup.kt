package de.sambalmueslie.openevent.core.platform.menu

import io.micronaut.context.annotation.Context
import io.micronaut.context.event.ApplicationEventListener
import io.micronaut.context.event.StartupEvent

@Context
class MenuSetup(private val service: MenuLayoutService) : ApplicationEventListener<StartupEvent> {

    override fun onApplicationEvent(event: StartupEvent) = service.setup()
}
