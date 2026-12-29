package de.sambalmueslie.openevent.core.module.group.search

import com.jillesvangurp.ktsearch.SearchResponse
import com.jillesvangurp.ktsearch.parseHit
import com.jillesvangurp.ktsearch.total
import de.sambalmueslie.openevent.config.OpenSearchConfig
import de.sambalmueslie.openevent.core.base.area.AreaChangeListener
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.schedule.ScheduleChangeListener
import de.sambalmueslie.openevent.core.base.schedule.ScheduleCrudService
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.module.group.GroupChangeListener
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.member.MemberChangeListener
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchEntry
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchResponse
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.db.AccountStorageService
import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest
import de.sambalmueslie.openevent.core.platform.search.common.BaseOpenSearchOperator
import de.sambalmueslie.openevent.core.platform.search.common.SearchClientFactory
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
open class GroupSearchOperator(
    private val service: GroupCrudService,
    memberService: MemberCrudService,
    private val areaService: AreaCrudService,
    private val scheduleService: ScheduleCrudService,
    private val accountService: AccountStorageService,
    private val timeProvider: TimeProvider,

    private val fieldMapping: GroupFieldMappingProvider,
    private val queryBuilder: GroupSearchQueryBuilder,
    config: OpenSearchConfig,
    openSearch: SearchClientFactory,
) : BaseOpenSearchOperator<GroupSearchEntry, GroupSearchRequest, GroupSearchResponse>(openSearch, "group", config, logger) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(GroupSearchOperator::class.java)
    }

    init {
        service.register(object : GroupChangeListener {
            override fun handleCreated(actor: Account, obj: Group) = handleChanged(obj)
            override fun handleUpdated(actor: Account, obj: Group) = handleChanged(obj)
            override fun handleSchedulesChanged(group: Group) = handleChanged(group)
            override fun handleSiteChanged(group: Group) = handleChanged(group)
            override fun handleDeleted(actor: Account, obj: Group) = deleteDocument(obj.id.toString())
        })
        memberService.register(object : MemberChangeListener {
            override fun handleCreated(actor: Account, obj: Member) = handleMemberChanged(obj)
            override fun handleUpdated(actor: Account, obj: Member) = handleMemberChanged(obj)
            override fun handleDeleted(actor: Account, obj: Member) = handleMemberChanged(obj)
        })
        scheduleService.register(object : ScheduleChangeListener {
            override fun handleUpdated(actor: Account, obj: Schedule) = service.getBySchedule(obj).forEach { handleChanged(it) }
        })
        areaService.register(object : AreaChangeListener {
            override fun handleUpdated(actor: Account, obj: Area) = service.getByArea(obj).forEach { handleChanged(it, false) }
        })
    }

    private fun handleMemberChanged(member: Member) {
        val group = service.get(member.groupId) ?: return
        handleChanged(group, false)
    }

    private fun handleChanged(group: Group, blocking: Boolean = true) {
        updateDocument(convert(group), blocking)
    }

    override fun getFieldMappingProvider() = fieldMapping
    override fun getSearchQueryBuilder() = queryBuilder

    override fun initialLoadPage(pageable: Pageable): Page<Pair<String, String>> {
        return service.getAll(pageable).map { convert(it) }
    }

    private fun convert(group: Group): Pair<String, String> {
        val input = GroupSearchEntryData.create(
            group,
            areaService.get(group.areaId),
            service.getSchedules(group),
            service.getProperties(group),
            service.getCategories(group),
            service.getAudiences(group),
            service.getMembers(group),
            service.getSite(group)
        )
        return Pair(input.id, mapper.writeValueAsString(input))
    }

    override fun processSearchResponse(
        actor: Account,
        request: SearchRequest,
        response: SearchResponse,
        pageable: Pageable
    ): GroupSearchResponse {
        val data = response.hits?.hits?.map { it.parseHit<GroupSearchEntryData>() } ?: emptyList()
        val accounts = accountService.getInfoByIds(data.flatMap { it.leaders + it.hosts }.toSet()).associateBy { it.id }
        val now = timeProvider.now()

        val content = data.map { entry ->
            val next = entry.schedules.flatMap { scheduleService.getNext(it.convert(), now, 1) }.minByOrNull { it.start }
            entry.convert(entry.leaders.mapNotNull { accounts[it] }, entry.hosts.mapNotNull { accounts[it] }, next)
        }
        return GroupSearchResponse(Page.of(content, pageable, response.total))
    }
}
