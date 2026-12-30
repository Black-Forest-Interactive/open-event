package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.music.api.KidsMusicSettings
import de.sambalmueslie.openevent.gateway.RequiresModule
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag
import java.time.LocalDate

@Controller("/api/portal/kids/music")
@Tag(name = "APP Kids Music API")
@RequiresModule(WorshipModule.KEY, GroupModule.KEY, SiteModule.KEY)
class KidsMusicController(private val service: KidsMusicGuardService) {

    @Get()
    fun getSites(auth: Authentication) = service.getSites(auth)

    @Get("/{siteId}")
    fun get(auth: Authentication, siteId: Long) = service.get(auth, siteId)

    @Put("/{siteId}/settings")
    fun updateSettings(auth: Authentication, siteId: Long, @Body request: KidsMusicSettings) = service.updateSettings(auth, siteId, request)

    @Put("/{siteId}/day/{date}")
    fun setSongs(auth: Authentication, siteId: Long, date: LocalDate, @Body songIds: List<Long>) = service.setSongs(auth, siteId, date, songIds)

    @Post("/{siteId}/day/{date}/mail")
    fun send(auth: Authentication, siteId: Long, date: LocalDate) = service.send(auth, siteId, date)
}
