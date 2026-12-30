package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentLinkService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.http.uri.UriBuilder
import jakarta.inject.Singleton

@Singleton
class KidsLinkService(
    private val linkService: GroupAppointmentLinkService,
    private val kidsGroupService: KidsGroupService,
    private val dayService: KidsDayService,
    private val serviceService: KidsServiceService,
    private val appointmentService: AppointmentCrudService,
    private val settingsService: SettingsService,
) {

    fun getLinks(kidsGroup: KidsGroup): Map<Long, String> {
        val url = settingsService.getShareUrl().ifBlank { return emptyMap() }
        val appointments = serviceService.get(dayService.getFrom(kidsGroup, null)).values.flatten().map { it.appointment }.filter { appointmentService.isOpen(it) }
        return appointmentService.getTokens(appointments).mapValues { UriBuilder.of(url).path("kids").path(it.value).toString() }
    }

    fun get(token: String): KidsLink? {
        val link = linkService.get(token) ?: return null
        val kidsGroup = kidsGroupService.get(link.group) ?: return null
        return KidsLink(link.account, link.group, kidsGroup)
    }
}
