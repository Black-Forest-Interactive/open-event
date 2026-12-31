package de.sambalmueslie.openevent.core.module.event


import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.announcement.AnnouncementCrudService
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.announcement.api.AnnouncementChangeRequest
import de.sambalmueslie.openevent.core.base.audience.AudienceCrudService
import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.CategoryCrudService
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.module.event.api.*
import de.sambalmueslie.openevent.core.module.event.contact.EventContact
import de.sambalmueslie.openevent.core.module.event.contact.EventContactService
import de.sambalmueslie.openevent.core.module.event.db.EventBookmarkRelation
import de.sambalmueslie.openevent.core.module.event.db.EventStorage
import de.sambalmueslie.openevent.core.module.event.image.BannerFileStorage
import de.sambalmueslie.openevent.core.module.event.location.EventLocationProvider
import de.sambalmueslie.openevent.core.module.event.location.LocationCrudService
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.location.api.LocationChangeRequest
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.share.ShareCrudService
import de.sambalmueslie.openevent.core.module.event.share.api.ShareChangeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.TicketCheckInService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.search.common.ChangeType
import de.sambalmueslie.openevent.core.platform.search.common.SearchUpdateEvent
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.forEachWithTryCatch
import de.sambalmueslie.openevent.logTimeMillisWithValue
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import java.time.LocalDateTime
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class EventCrudService(
    private val storage: EventStorage,
    private val locationCrudService: LocationCrudService,
    private val registrationCrudService: RegistrationCrudService,
    private val categoryCrudService: CategoryCrudService,
    private val audienceCrudService: AudienceCrudService,
    private val announcementCrudService: AnnouncementCrudService,
    private val shareCrudService: ShareCrudService,
    private val contactService: EventContactService,
    private val ticketCheckInService: TicketCheckInService,
    private val bannerFiles: BannerFileStorage,
    private val locationProviders: List<EventLocationProvider>,
    private val reservations: List<EventReservation>,
) : BaseCrudService<Long, Event, EventChangeRequest, EventChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(EventCrudService::class.java)
    }

    private var searchListener: EventSearchListener? = null

    fun registerSearch(listener: EventSearchListener) {
        this.searchListener = listener
    }

    fun create(actor: Account, request: EventChangeRequest): Event {
        isValid(request)
        registrationCrudService.isValid(request.registration)
        val result = storage.create(request, actor)
        val categories = categoryCrudService.getByIds(request.categoryIds)
        if (categories.isNotEmpty()) storage.setCategories(result, categories)

        val audiences = audienceCrudService.getByIds(request.audienceIds)
        if (audiences.isNotEmpty()) storage.setAudiences(result, audiences)

        request.location?.let { locationCrudService.create(actor, result, it) }
        registrationCrudService.create(actor, result, request.registration)
        shareCrudService.create(actor, result, ShareChangeRequest(request.shared))
        request.contact?.let { contactService.set(result.id, it) }

        notifyCreated(actor, result)
        updateSearch(actor, result, ChangeType.CREATED)
        return result
    }

    override fun isValid(request: EventChangeRequest) {
        if (request.title.isBlank()) throw InvalidRequestException("Title cannot be blank")
        request.contact?.let { contactService.validate(it) }
    }

    private fun updateSearch(actor: Account, event: Event, type: ChangeType) {
        if (this.searchListener == null) return
        val info = getInfo(event, actor)
        this.searchListener?.updateSearch(SearchUpdateEvent(info, type))
    }

    override fun update(actor: Account, id: Long, request: EventChangeRequest): Event {
        val event = storage.get(id) ?: return super.update(actor, id, request)
        isValid(request)
        registrationCrudService.validateUpdate(event, request.registration)
        if (request.status == EventStatus.CANCELED) release(actor, event) else reservations.forEach { it.move(actor, event, request) }
        val location = locationProviders.firstNotNullOfOrNull { it.getLocation(event) } ?: request.location
        return update(actor, event, request.copy(location = location))
    }

    private fun update(actor: Account, event: Event, request: EventChangeRequest): Event {
        val oldRegistration = registrationCrudService.findByEvent(event)
        val result = super.update(actor, event.id, request)
        val categories = categoryCrudService.getByIds(request.categoryIds)
        storage.setCategories(result, categories)

        val audiences = audienceCrudService.getByIds(request.audienceIds)
        storage.setAudiences(result, audiences)

        if (request.location == null) {
            locationCrudService.deleteByEvent(actor, result)
        } else {
            locationCrudService.updateByEvent(actor, result, request.location)
        }
        request.contact?.let { contactService.set(result.id, it) }
        val newRegistration = registrationCrudService.updateByEvent(actor, result, request.registration)
        if (oldRegistration != null && newRegistration.maxGuestAmount > oldRegistration.maxGuestAmount) {
            registrationCrudService.promoteWaitlisted(actor, newRegistration)
        }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    override fun delete(actor: Account, id: Long): Event? {
        val event = storage.get(id) ?: return null
        release(actor, event)
        locationCrudService.deleteByEvent(actor, event)
        registrationCrudService.deleteByEvent(actor, event)
        shareCrudService.deleteByEvent(actor, event)
        contactService.delete(event.id)
        val result = super.delete(actor, id) ?: return null
        updateSearch(actor, result, ChangeType.DELETED)
        return result
    }


    private fun release(actor: Account, event: Event) = reservations.forEachWithTryCatch { it.release(actor, event) }

    fun setStatus(actor: Account, id: Long, value: EventStatus): Event? {
        val result = storage.setStatus(id, value) ?: return null
        if (value == EventStatus.CANCELED) release(actor, result)
        notify { it.statusChanged(actor, result) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun cancel(actor: Account, id: Long, reason: String): Event? {
        val result = storage.setStatus(id, EventStatus.CANCELED) ?: return null
        release(actor, result)
        notify { it.canceled(actor, result, reason) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun setPublished(actor: Account, id: Long, value: PatchRequest<Boolean>): Event? {
        val result = storage.setPublished(id, value) ?: return null
        notify { it.publishedChanged(actor, result) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun setFeatured(actor: Account, id: Long, value: PatchRequest<Boolean>): Event? {
        val result = storage.setFeatured(id, value) ?: return null
        notify { it.featuredChanged(actor, result) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun setTitle(actor: Account, id: Long, value: PatchRequest<String>): Event? {
        val result = storage.setTitle(id, value) ?: return null
        notify { it.titleChanged(actor, result) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun setShortText(actor: Account, id: Long, value: PatchRequest<String>): Event? {
        val result = storage.setShortText(id, value) ?: return null
        notify { it.shortTextChanged(actor, result) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun setLongText(actor: Account, id: Long, value: PatchRequest<String>): Event? {
        val result = storage.setLongText(id, value) ?: return null
        notify { it.longTextChanged(actor, result) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun setTags(actor: Account, id: Long, value: PatchRequest<Set<String>>): Event? {
        val result = storage.setTags(id, value) ?: return null
        notify { it.tagsChanged(actor, result) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun setText(actor: Account, id: Long, request: EventUpdateTextRequest): Event? {
        val result = storage.setText(id, request) ?: return null
        notify { it.textChanged(actor, result) }
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }


    fun setCategories(actor: Account, id: Long, categoryIds: PatchRequest<Set<Long>>): Event? {
        val event = get(id) ?: return null
        val categories = categoryCrudService.getByIds(categoryIds.value)
        storage.setCategories(event, categories)
        notify { it.categoryChanged(actor, event) }
        updateSearch(actor, event, ChangeType.UPDATED)
        return event
    }

    fun setAudiences(actor: Account, id: Long, audienceIds: PatchRequest<Set<Long>>): Event? {
        val event = get(id) ?: return null
        val audiences = audienceCrudService.getByIds(audienceIds.value)
        storage.setAudiences(event, audiences)
        notify { it.audienceChanged(actor, event) }
        updateSearch(actor, event, ChangeType.UPDATED)
        return event
    }


    fun setLocation(actor: Account, id: Long, request: LocationChangeRequest): Event? {
        val result = storage.setHasLocation(id, true) ?: return null
        locationCrudService.updateByEvent(actor, result, request)
        updateSearch(actor, result, ChangeType.UPDATED)
        return result
    }

    fun setShared(account: Account, id: Long, value: PatchRequest<Boolean>): EventInfo? {
        val event = storage.get(id) ?: return null
        shareCrudService.setEnabled(account, event, value)
        return getInfo(event, account)
    }

    fun getLocation(id: Long): Location? {
        val event = get(id) ?: return null
        return locationCrudService.findByEvent(event)
    }

    fun getContact(id: Long): EventContact? = contactService.get(id)

    fun getRegistration(id: Long): Registration? {
        val event = get(id) ?: return null
        return registrationCrudService.findByEvent(event)
    }

    fun getCategories(id: Long): List<Category> {
        val event = get(id) ?: return emptyList()
        return storage.getCategories(event)
    }

    fun getAudiences(id: Long): List<Audience> {
        val event = get(id) ?: return emptyList()
        return storage.getAudiences(event)
    }

    fun getInfo(id: Long, account: Account?): EventInfo? {
        return logger.logTimeMillisWithValue("[$id] get event info") {
            get(id)?.let { getInfo(it, account) }
        }
    }

    fun getInfo(event: Event, account: Account?): EventInfo {
        val location = locationCrudService.findByEvent(event)
        val registration = registrationCrudService.findInfoByEvent(event)
        val categories = storage.getCategories(event)
        val audiences = storage.getAudiences(event)
        val share = shareCrudService.getInfo(event, account)
        val bookmarked = account?.let { storage.isBookmarked(event, it) } ?: false
        val canEdit = event.owner.id == account?.id
        val canScanTickets = registration?.registration?.ticketsEnabled == true && account != null && ticketCheckInService.canScan(event, account)
        return EventInfo(event, location, registration, audiences, categories, share, bookmarked, canEdit, bannerFiles.exists(event.id), canScanTickets)
    }

    fun getInfos(pageable: Pageable): Page<EventInfo> {
        return convertInfo(getAll(pageable))
    }

    fun getInfosByStart(from: LocalDateTime, to: LocalDateTime): List<EventInfo> {
        return PageableSequence { convertInfo(storage.getByStart(from, to, it)) }.toList()
    }

    fun setBookmarked(actor: Account, event: Event) {
        storage.setBookmarked(event, actor)
        updateSearch(actor, event, ChangeType.UPDATED)
    }

    fun clearBookmarked(actor: Account, event: Event) {
        storage.clearBookmarked(event, actor)
        updateSearch(actor, event, ChangeType.UPDATED)
    }

    fun getBookmarks(id: Long): List<EventBookmarkRelation> {
        return storage.getBookmarks(id)
    }

    fun getBookmarks(ids: Set<Long>): List<EventBookmarkRelation> {
        return storage.getBookmarks(ids)
    }

    fun getInfoByIds(ids: Set<Long>): List<EventInfo> {
        return convertInfo(getByIds(ids))
    }

    fun getOwned(owner: Account, pageable: Pageable): Page<Event> {
        return storage.getOwned(owner, pageable)
    }

    fun getUpcoming(ownerIds: Set<Long>, eventIds: Set<Long>, pageable: Pageable): Page<Event> {
        if (ownerIds.isEmpty() && eventIds.isEmpty()) return Page.empty()
        return storage.getUpcoming(ownerIds, eventIds, pageable)
    }


    internal fun convertInfo(events: Page<Event>, account: Account? = null): Page<EventInfo> {
        val eventIds = events.content.map { it.id }.toSet()
        val locations = locationCrudService.findByEventIds(eventIds).associateBy { it.eventId }
        val registrations = registrationCrudService.findInfosByEventIds(eventIds).associateBy { it.registration.eventId }
        val categories = storage.getCategoriesByEventIds(eventIds)
        val audiences = storage.getAudiencesByEventIds(eventIds)
        val shares = shareCrudService.findInfosByEventIds(eventIds, account).associateBy { it.share.eventId }
        val bookmarks = account?.let { storage.getBookmarked(it, eventIds) } ?: emptySet()
        val canEdit = events.content.associate { it.id to (it.owner.id == account?.id) }
        return events.map {
            EventInfo(
                it,
                locations[it.id],
                registrations[it.id],
                audiences[it.id] ?: emptyList(),
                categories[it.id] ?: emptyList(),
                shares[it.id],
                bookmarks.contains(it.id),
                canEdit[it.id] ?: false,
                bannerFiles.exists(it.id)
            )
        }
    }

    internal fun convertInfo(events: List<Event>, account: Account? = null): List<EventInfo> {
        val eventIds = events.map { it.id }.toSet()
        val locations = locationCrudService.findByEventIds(eventIds).associateBy { it.eventId }
        val registrations = registrationCrudService.findInfosByEventIds(eventIds).associateBy { it.registration.eventId }
        val categories = storage.getCategoriesByEventIds(eventIds)
        val audiences = storage.getAudiencesByEventIds(eventIds)
        val shares = shareCrudService.findInfosByEventIds(eventIds, account).associateBy { it.share.eventId }
        val bookmarks = account?.let { storage.getBookmarked(it, eventIds) } ?: emptySet()
        val canEdit = events.associate { it.id to (it.owner.id == account?.id) }
        return events.map {
            EventInfo(
                it,
                locations[it.id],
                registrations[it.id],
                audiences[it.id] ?: emptyList(),
                categories[it.id] ?: emptyList(),
                shares[it.id],
                bookmarks.contains(it.id),
                canEdit[it.id] ?: false,
                bannerFiles.exists(it.id)
            )
        }
    }

    fun getStats(): List<EventStats> {
        return PageableSequence { getInfos(it) }.mapNotNull { convertStats(it) }.toList()
    }

    private fun convertStats(info: EventInfo): EventStats? {
        val registration = info.registration ?: return null

        val totalAmount = registration.registration.maxGuestAmount

        var participantsSize = 0L
        var participantsAmount = 0L
        var waitingListSize = 0L
        var waitingListAmount = 0L

        registration.participants.forEach { p ->
            if (p.waitingList) {
                waitingListSize++
                waitingListAmount += p.size
            } else {
                participantsSize++
                participantsAmount += p.size
            }
        }

        val isFull = totalAmount in 1..participantsAmount
        val isEmpty = participantsSize <= 0
        return EventStats(
            info.event,
            isFull,
            isEmpty,
            participantsSize,
            participantsAmount,
            waitingListSize,
            waitingListAmount
        )
    }

    fun addAnnouncement(actor: Account, id: Long, request: AnnouncementChangeRequest): Event? {
        val event = get(id) ?: return null
        val announcement = announcementCrudService.create(actor, request)
        storage.add(event, announcement)
        notify { it.announcementAdded(actor, event, announcement) }
        updateSearch(actor, event, ChangeType.UPDATED)
        return event
    }

    fun removeAnnouncement(actor: Account, id: Long, announcementId: Long): Event? {
        val event = get(id) ?: return null
        val announcement = announcementCrudService.get(announcementId) ?: return event
        if (!storage.isAssigned(event, announcement)) return event

        storage.remove(event, announcement)
        notify { it.announcementRemoved(actor, event, announcement) }

        announcementCrudService.delete(actor, announcementId)

        updateSearch(actor, event, ChangeType.UPDATED)
        return event
    }

    fun getAnnouncements(id: Long, pageable: Pageable): Page<Announcement> {
        val event = get(id) ?: return Page.empty()
        return storage.getAnnouncements(event, pageable)
    }


}
