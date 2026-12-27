package de.sambalmueslie.openevent.core.module.group.member

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberConverter
import de.sambalmueslie.openevent.core.module.group.member.db.MemberData
import de.sambalmueslie.openevent.core.module.group.member.db.MemberRepository
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorageService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class MemberStorageServiceTest {

    private val now = LocalDateTime.of(2026, 1, 1, 0, 0)
    private val repository = mockk<MemberRepository>()
    private val service = MemberStorageService(repository, MemberConverter(), CacheService(), { now }, mockk())

    private val group = Group(1, GroupType.TEAM, "title", "", "", GroupStatus.ACTIVE, 5)
    private val account = Account(20, null, "account", "", now, null, false, false)
    private val request = MemberChangeRequest(MemberRole.MEMBER, MemberStatus.REQUESTED, "", false, false, null)

    @Test
    fun accountCanJoinGroupOnlyOnce() {
        every { repository.existsByGroupIdAndAccountId(1, 20) } returnsMany listOf(false, true)
        every { repository.save(any<MemberData>()) } answers { firstArg() }

        val member = service.create(request, account, group)
        assertEquals(1, member.groupId)
        assertEquals(20, member.accountId)

        assertThrows(InvalidRequestException::class.java) { service.create(request, account, group) }
        verify(exactly = 1) { repository.save(any<MemberData>()) }
    }
}
