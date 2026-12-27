package de.sambalmueslie.openevent.testdata

import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventChangeRequest
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.location.api.LocationChangeRequest
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account
import java.time.LocalDateTime

/**
 * Reusable test data for events. The location is optional — pass `location = null` to create an event
 * without a location (e.g. to then exercise [de.sambalmueslie.openevent.core.module.event.location.LocationCrudService]
 * create paths directly). categoryIds / audienceIds default to empty; pass persisted ids from
 * [CategoryTestData] for richer scenarios.
 */
object EventTestData {

    fun createRequest(
        start: LocalDateTime = LocalDateTime.of(2023, 10, 1, 20, 15),
        finish: LocalDateTime = LocalDateTime.of(2023, 10, 1, 22, 15),
        title: String = "title",
        shortText: String = "short",
        longText: String = "long",
        imageUrl: String = "image",
        iconUrl: String = "icon",
        categoryIds: Set<Long> = emptySet(),
        audienceIds: Set<Long> = emptySet(),
        location: LocationChangeRequest? = LocationTestData.createRequest(),
        registration: RegistrationChangeRequest = RegistrationChangeRequest(10, true, false),
        status: EventStatus = EventStatus.ACTIVE,
        published: Boolean = true,
        shared: Boolean = true,
        tags: Set<String> = setOf("tag"),
    ) = EventChangeRequest(
        start, finish, title, shortText, longText, imageUrl, iconUrl,
        categoryIds, audienceIds, location, registration, status, published, shared, tags,
    )

    fun create(
        service: EventCrudService,
        actor: Account,
        request: EventChangeRequest = createRequest(),
    ): Event = service.create(actor, request)

}
