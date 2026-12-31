package de.sambalmueslie.openevent.core.module.event.search

import de.sambalmueslie.openevent.core.module.event.api.EventInfo
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.db.EventBookmarkRelation
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchEntry
import de.sambalmueslie.openevent.core.module.event.search.api.OwnParticipation
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.search.common.DateSerializer
import de.sambalmueslie.openevent.core.platform.search.common.DateTimeSerializer
import kotlinx.serialization.Serializable
import org.jsoup.Jsoup
import java.time.LocalDate
import java.time.LocalDateTime


@Serializable
data class EventSearchEntryData(
    var id: String,
    @Serializable(with = DateTimeSerializer::class) var created: LocalDateTime,
    @Serializable(with = DateTimeSerializer::class) var updated: LocalDateTime,
    @Serializable(with = DateTimeSerializer::class) var start: LocalDateTime,
    @Serializable(with = DateTimeSerializer::class) var finish: LocalDateTime,
    @Serializable(with = DateSerializer::class) var date: LocalDate,
    var title: String,
    var shortText: String,
    var longText: String,
    var status: EventStatus,
    var published: Boolean,
    var featured: Boolean,
    var shared: Boolean,
    var owner: Long,

    var hasLocation: Boolean,
    var street: String?,
    var streetNumber: String?,
    var zip: String?,
    var city: String?,
    var country: String?,
    var geoPoint: List<Double>,
    var lat: Double?,
    var lon: Double?,

    var hasSpaceLeft: Boolean,
    var maxGuestAmount: Int,
    var amountAccepted: Int,
    var amountOnWaitingList: Int,
    var remainingSpace: Int,
    var participant: Set<Long>,
    var bookmarks: Set<Long>,
    var categories: Set<String>,
    var audiences: Set<String>,
    var tags: Set<String>,
    var publicAddress: Boolean = false,

    ) {

    companion object {

        fun create(info: EventInfo, bookmarks: List<EventBookmarkRelation>): EventSearchEntryData {
            val e = info.event
            val l = info.location
            val r = info.registration
            val p = r?.participants ?: emptyList()
            val c = info.categories
            val a = info.audiences
            info.share

            val (waitingList, accepted) = p.partition { it.waitingList }
            val maxGuestAmount = r?.registration?.maxGuestAmount ?: 0
            val amountAccepted = accepted.sumOf { it.size }.toInt()
            val amountOnWaitingList = waitingList.sumOf { it.size }.toInt()
            val remainingSpace = maxGuestAmount - amountAccepted - (r?.heldPlaces ?: 0).toInt()
            val hasSpaceLeft = remainingSpace > 0

            return EventSearchEntryData(
                e.id.toString(),
                e.created,
                e.changed ?: e.created,
                e.start,
                e.finish,
                e.start.toLocalDate(),
                e.title,
                Jsoup.parse(e.shortText).text(),
                Jsoup.parse(e.longText).text(),
                e.status,
                e.published,
                e.featured,
                info.share?.share?.enabled ?: false,
                e.owner.id,

                l != null,
                l?.street,
                l?.streetNumber,
                l?.zip,
                l?.city,
                l?.country,
                l?.let { listOf(it.lon, it.lat) } ?: emptyList(),
                l?.lat,
                l?.lon,

                hasSpaceLeft,
                maxGuestAmount,
                amountAccepted,
                amountOnWaitingList,
                remainingSpace,

                p.map { it.author.id }.toSet(),
                bookmarks.map { it.accountId }.toSet(),
                c.map { it.name }.toSet(),
                a.map { it.name }.toSet(),
                info.event.tags,
                l?.publicAddress ?: false,
            )
        }
    }


    fun convert(actor: Account, owner: AccountInfo, ownTickets: Int, ownParticipation: OwnParticipation? = null): EventSearchEntry {
        return EventSearchEntry(
            id,
            created,
            updated,
            start,
            finish,
            title,
            shortText,
            longText,
            status,
            published,
            featured,
            bookmarks.contains(actor.id),
            shared,
            owner,
            hasLocation,
            street ?: "",
            streetNumber ?: "",
            zip ?: "",
            city ?: "",
            country ?: "",
            lat ?: 0.0,
            lon ?: 0.0,
            hasSpaceLeft,
            maxGuestAmount,
            amountAccepted,
            amountOnWaitingList,
            remainingSpace,
            this.owner == actor.id,
            participant.contains(actor.id),
            ownTickets,
            categories,
            audiences,
            tags,
            publicAddress,
            ownParticipation,
        )
    }

}
