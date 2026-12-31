package de.sambalmueslie.openevent.core.logic.site

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.site.SiteChangeListener
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.AddressTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.data.model.Pageable
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.*
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@MicronautTest
class SiteCrudServiceTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var addressService: AddressCrudService

    @Inject
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var service: SiteCrudService

    private val permissionSetRequest = PermissionSetChangeRequest("Leitung", "description", setOf("group.read", "group.manage"))

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private fun registerListener(): SiteChangeListener {
        val listener = mockk<SiteChangeListener>()
        service.register(listener)
        every { listener.handleCreated(any(), any()) } just Runs
        every { listener.handleUpdated(any(), any()) } just Runs
        every { listener.handleDeleted(any(), any()) } just Runs
        return listener
    }

    @Test
    fun create() {
        val actor = AccountTestData.createActor(accountStorage)
        val listener = registerListener()

        val request = SiteTestData.createRequest()
        val site = service.create(actor, request)

        assertTrue(site.id > 0)
        assertEquals(request.name, site.name)
        assertEquals(request.description, site.description)
        assertEquals(request.status, site.status)
        assertEquals(request.imageUrl, site.imageUrl)
        assertEquals(request.address.street, service.getAddress(site)!!.street)
        verify(exactly = 1) { listener.handleCreated(actor, site) }
    }

    @Test
    fun addressBelongsToTheSystemAccount() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(service, actor)

        assertEquals(accountService.getSystemAccount().id, addressService.getData(site.addressId)!!.accountId)
        assertTrue(addressService.getAllForAccount(actor, Pageable.from(0)).isEmpty)
    }

    @Test
    fun getAll() {
        val actor = AccountTestData.createActor(accountStorage)
        val first = SiteTestData.create(service, actor, SiteTestData.createRequest(name = "first"))
        val second = SiteTestData.create(service, actor, SiteTestData.createRequest(name = "second"))

        assertEquals(first, service.get(first.id))
        assertNull(service.get(-1))
        assertEquals(setOf(first, second), service.getAll(Pageable.from(0)).content.toSet())
    }

    @Test
    fun updateKeepsTheAddress() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(service, actor)
        val listener = registerListener()

        val request = SiteTestData.updateRequest()
        val updated = service.update(actor, site.id, request)

        assertEquals(site.copy(name = request.name, description = request.description, status = request.status, imageUrl = request.imageUrl), updated)
        assertEquals(request.address.street, service.getAddress(updated)!!.street)
        verify(exactly = 1) { listener.handleUpdated(actor, updated) }
    }

    @Test
    fun updateCreatesWhenMissing() {
        val actor = AccountTestData.createActor(accountStorage)
        val listener = registerListener()

        val site = service.update(actor, -1, SiteTestData.updateRequest())

        assertNotNull(service.getAddress(site))
        verify(exactly = 1) { listener.handleCreated(actor, site) }
        verify(exactly = 0) { listener.handleUpdated(any(), any()) }
    }

    @Test
    fun deleteRemovesTheAddress() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(service, actor)
        val listener = registerListener()

        assertEquals(site, service.delete(actor, site.id))

        assertNull(service.get(site.id))
        assertNull(addressService.get(site.addressId))
        assertNull(service.delete(actor, site.id))
        verify(exactly = 1) { listener.handleDeleted(actor, site) }
    }

    @Test
    fun invalidRequestsAreRejected() {
        val actor = AccountTestData.createActor(accountStorage)
        listOf(
            SiteTestData.createRequest(name = " "),
            SiteTestData.createRequest(address = AddressTestData.createRequest(street = " ")),
            SiteTestData.createRequest(address = AddressTestData.createRequest(zip = " ")),
            SiteTestData.createRequest(address = AddressTestData.createRequest(city = " ")),
        ).forEach { assertThrows(InvalidRequestException::class.java) { service.create(actor, it) } }

        assertTrue(service.getAll(Pageable.from(0)).isEmpty)
        assertTrue(addressService.getAllForAccount(accountService.getSystemAccount(), Pageable.from(0)).isEmpty)
    }

    @Test
    fun permissionSetsBelongToOneSite() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(service, actor)
        val other = SiteTestData.create(service, actor)

        val permissionSet = service.createPermissionSet(actor, site, permissionSetRequest)

        assertEquals(permissionSetRequest.name, permissionSet.name)
        assertEquals(permissionSetRequest.roles, permissionSet.roles)
        assertEquals(listOf(permissionSet), service.getPermissionSets(site))
        assertTrue(service.getPermissionSets(other).isEmpty())
        assertNull(service.updatePermissionSet(actor, other, permissionSet.id, permissionSetRequest))
        assertNull(service.deletePermissionSet(actor, other, permissionSet.id))
        assertEquals(listOf(permissionSet), service.getPermissionSets(site))
    }

    @Test
    fun updateAndDeletePermissionSet() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(service, actor)
        val permissionSet = service.createPermissionSet(actor, site, permissionSetRequest)

        val updated = service.updatePermissionSet(actor, site, permissionSet.id, permissionSetRequest.copy(name = "Team", roles = setOf("group.read")))
        assertEquals(permissionSet.copy(name = "Team", roles = setOf("group.read")), updated)
        assertEquals(listOf(updated), service.getPermissionSets(site))

        assertEquals(updated, service.deletePermissionSet(actor, site, permissionSet.id))
        assertTrue(service.getPermissionSets(site).isEmpty())
        assertNull(permissionSetService.get(permissionSet.id))
    }

    @Test
    fun invalidPermissionSetsAreRejected() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(service, actor)
        val permissionSet = service.createPermissionSet(actor, site, permissionSetRequest)

        listOf(
            permissionSetRequest.copy(name = " "),
            permissionSetRequest.copy(name = "x".repeat(256)),
            permissionSetRequest.copy(roles = setOf("group.read", "unknown")),
        ).forEach {
            assertThrows(InvalidRequestException::class.java) { service.createPermissionSet(actor, site, it) }
            assertThrows(InvalidRequestException::class.java) { service.updatePermissionSet(actor, site, permissionSet.id, it) }
        }
        assertEquals(listOf(permissionSet), service.getPermissionSets(site))
        assertEquals(setOf("group.read", "group.manage", "room.book", "room.manage", "venue.manage", "ticket.scan", "song.read", "song.manage", "service.read", "service.manage", "notice.manage"), service.getRoles())
    }

    @Test
    fun deletingTheSiteRemovesItsPermissionSets() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(service, actor)
        val permissionSet = service.createPermissionSet(actor, site, permissionSetRequest)

        service.delete(actor, site.id)

        assertNull(permissionSetService.get(permissionSet.id))
    }

    @Test
    fun accountsAreAssignedToPermissionSets() {
        val actor = AccountTestData.createActor(accountStorage)
        val other = accountStorage.create(AccountTestData.accountRequest(externalId = "other"))
        val site = SiteTestData.create(service, actor)
        val first = service.createPermissionSet(actor, site, permissionSetRequest)
        val second = service.createPermissionSet(actor, site, permissionSetRequest)

        repeat(2) { permissionSetService.assign(first, other) }
        permissionSetService.assign(second, other)

        assertEquals(listOf(other), permissionSetService.getAccounts(first))
        assertEquals(listOf(first, second), permissionSetService.getByAccount(other))
        assertTrue(permissionSetService.getByAccount(actor).isEmpty())

        permissionSetService.revoke(first, other)
        assertEquals(listOf(second), permissionSetService.getByAccount(other))

        service.deletePermissionSet(actor, site, second.id)
        assertTrue(permissionSetService.getByAccount(other).isEmpty())
    }

    @Test
    fun rolesOnlyCountForTheirSite() {
        val actor = AccountTestData.createActor(accountStorage)
        val other = accountStorage.create(AccountTestData.accountRequest(externalId = "other"))
        val north = SiteTestData.create(service, actor)
        val south = SiteTestData.create(service, actor)
        val read = service.createPermissionSet(actor, north, permissionSetRequest.copy(roles = setOf("group.read")))
        val manage = service.createPermissionSet(actor, north, permissionSetRequest.copy(roles = setOf("group.manage")))
        val southRead = service.createPermissionSet(actor, south, permissionSetRequest.copy(roles = setOf("group.read")))

        assertTrue(service.getRoles(north, other).isEmpty())

        permissionSetService.assign(read, other)
        assertEquals(setOf(SiteRole.GROUP_READ), service.getRoles(north, other))
        assertTrue(service.hasRole(north, other, SiteRole.GROUP_READ))
        assertFalse(service.hasRole(north, other, SiteRole.GROUP_MANAGE))
        assertFalse(service.hasRole(south, other, SiteRole.GROUP_READ))
        assertFalse(service.hasRole(north, actor, SiteRole.GROUP_READ))

        listOf(manage, southRead).forEach { permissionSetService.assign(it, other) }
        assertEquals(setOf(SiteRole.GROUP_READ, SiteRole.GROUP_MANAGE), service.getRoles(north, other))
        assertEquals(setOf(SiteRole.GROUP_READ), service.getRoles(south, other))

        permissionSetService.revoke(read, other)
        service.updatePermissionSet(actor, north, manage.id, permissionSetRequest.copy(roles = emptySet()))
        assertTrue(service.getRoles(north, other).isEmpty())
    }
}
