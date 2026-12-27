package de.sambalmueslie.openevent.core.logic.group

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.address.db.AddressStorage
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.area.db.AreaStorage
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.base.permission.db.PermissionSetStorage
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.db.GroupStorage
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorage
import de.sambalmueslie.openevent.core.module.site.db.SiteStorage
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.site.room.db.RoomStorage
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.AddressTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors

@MicronautTest(transactional = false)
class RoomBookingConcurrencyTest : TimeBasedTest() {

    companion object {
        private const val THREADS = 4
        private const val ROUNDS = 25L
    }

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var addressStorage: AddressStorage

    @Inject
    lateinit var areaStorage: AreaStorage

    @Inject
    lateinit var groupStorage: GroupStorage

    @Inject
    lateinit var siteStorage: SiteStorage

    @Inject
    lateinit var roomStorage: RoomStorage

    @Inject
    lateinit var memberStorage: MemberStorage

    @Inject
    lateinit var permissionSetStorage: PermissionSetStorage

    @Inject
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var accessService: RoomAccessService

    @Inject
    lateinit var service: RoomBookingCrudService

    @Test
    fun simultaneousBookingsHaveExactlyOneWinner() {
        val account = accountStorage.create(AccountTestData.accountRequest(externalId = "concurrent-booker"))
        val address = addressStorage.create(AddressTestData.createRequest(), false, account)
        val site = siteStorage.create(SiteTestData.createRequest(), address)
        val room = roomStorage.create(RoomChangeRequest("Saal", "", null, null, RoomType.OTHER, RoomStatus.ACTIVE, false), site)
        val area = areaStorage.create(AreaChangeRequest("concurrent", 49.0, 8.4, 1500), emptyMap())
        val group = groupStorage.create(GroupChangeRequest(GroupType.TEAM, "title", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        val member = memberStorage.create(MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null), account, group)
        val permissionSet = permissionSetStorage.create(PermissionSetChangeRequest("booking", "", setOf("room.book")), emptyMap())
        siteStorage.assign(site, permissionSet)
        permissionSetService.assign(permissionSet, account)
        accessService.assign(room, group)
        val barrier = CyclicBarrier(THREADS)
        val executor = Executors.newFixedThreadPool(THREADS)

        try {
            repeat(ROUNDS.toInt()) { round ->
                val start = timestamp.plusDays(round + 1L)
                val request = RoomBookingChangeRequest("Probe", start, start.plusHours(1))
                val results = executor.invokeAll(List(THREADS) {
                    Callable {
                        barrier.await()
                        runCatching { service.create(account, room, group, request) }
                    }
                }).map { it.get() }

                assertEquals(1, results.count { it.isSuccess })
                assertTrue(results.mapNotNull { it.exceptionOrNull() }.all { it is InvalidRequestException })
            }
            assertEquals(ROUNDS.toInt(), service.get(room, timestamp, timestamp.plusDays(ROUNDS + 1)).size)
        } finally {
            executor.shutdownNow()
            roomStorage.delete(room.id)
            siteStorage.delete(site.id)
            permissionSetStorage.delete(permissionSet.id)
            memberStorage.delete(member.id)
            groupStorage.delete(group.id)
            areaStorage.delete(area.id)
            addressStorage.delete(address.id)
            accountStorage.delete(account.id)
        }
    }
}
