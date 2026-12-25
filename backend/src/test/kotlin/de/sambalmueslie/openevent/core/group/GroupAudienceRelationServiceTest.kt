package de.sambalmueslie.openevent.core.group

import de.sambalmueslie.openevent.core.audience.api.Audience
import de.sambalmueslie.openevent.core.audience.db.AudienceStorage
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.group.api.GroupStatus
import de.sambalmueslie.openevent.core.group.api.GroupType
import de.sambalmueslie.openevent.core.group.db.GroupAudienceRelation
import de.sambalmueslie.openevent.core.group.db.GroupAudienceRelationRepository
import de.sambalmueslie.openevent.core.group.db.GroupAudienceRelationService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class GroupAudienceRelationServiceTest {

    private val repository = mockk<GroupAudienceRelationRepository>(relaxed = true)
    private val service = GroupAudienceRelationService(repository, mockk<AudienceStorage>())
    private val group = Group(1, GroupType.HOME, "title", "", "", GroupStatus.ACTIVE, 5)

    private fun audience(value: Long) = mockk<Audience> { every { id } returns value }

    @Test
    fun setAddsMissingAndRemovesObsolete() {
        every { repository.findByGroupId(1) } returns listOf(GroupAudienceRelation(1, 10), GroupAudienceRelation(1, 11))

        service.set(group, listOf(audience(11), audience(12)))

        verify(exactly = 1) { repository.saveAll(listOf(GroupAudienceRelation(1, 12))) }
        verify(exactly = 1) { repository.deleteByAudienceIdAndGroupId(10, 1) }
        verify(exactly = 0) { repository.deleteByAudienceIdAndGroupId(11, 1) }
    }
}
