package de.sambalmueslie.openevent.gateway.backoffice.account

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.address.api.AddressChangeRequest
import de.sambalmueslie.openevent.core.module.event.api.EventChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.*
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.core.platform.search.api.AccountSearchRequest
import de.sambalmueslie.openevent.core.platform.search.api.AccountSearchResponse
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.http.annotation.*
import io.micronaut.security.authentication.Authentication
import io.swagger.v3.oas.annotations.tags.Tag

@Controller("/api/backoffice/account")
@Tag(name = "BACKOFFICE Account API")
class AccountController(private val service: AccountGuardService) {

    @Get("/validate")
    fun validate(auth: Authentication, @QueryValue lang: String) = service.validate(auth, lang)

    @Get("/{id}")
    fun get(auth: Authentication, id: Long) = service.get(auth, id)

    @Get("/{id}/profile")
    fun getProfile(auth: Authentication, id: Long) = service.getProfile(auth, id)

    @Get("/{id}/preferences")
    fun getPreferences(auth: Authentication, id: Long) = service.getPreferences(auth, id)

    @Get("/{id}/address")
    fun getAddress(auth: Authentication, id: Long, pageable: Pageable) = service.getAddress(auth, id, pageable)

    @Post("/{id}/address")
    fun createAddress(auth: Authentication, id: Long, @Body request: AddressChangeRequest) = service.createAddress(auth, id, request)

    @Post("/{id}/address/import")
    fun importLocations(auth: Authentication, id: Long) = service.importLocations(auth, id)

    @Get("/{id}/event")
    fun getEvent(auth: Authentication, id: Long, pageable: Pageable) = service.getEvent(auth, id, pageable)

    @Post("/{id}/event")
    fun createEvent(auth: Authentication, id: Long, @Body request: EventChangeRequest) = service.createEvent(auth, id, request)

    @Get("/review")
    fun getByStatus(auth: Authentication, @QueryValue status: AccountStatus, @QueryValue(defaultValue = "") search: String, pageable: Pageable) =
        service.getByStatus(auth, status, search, pageable)

    @Get("/{id}/review")
    fun getReview(auth: Authentication, id: Long) = service.getReview(auth, id)

    @Put("/confirmed")
    fun confirm(auth: Authentication, @Body request: PatchRequest<Set<Long>>) = service.confirm(auth, request.value)

    @Put("/{id}/disabled")
    fun disable(auth: Authentication, id: Long, @Body request: AccountDisableRequest) = service.disable(auth, id, request)

    @Delete("/{id}/disabled")
    fun enable(auth: Authentication, id: Long) = service.enable(auth, id)

    @Post("/search")
    fun search(auth: Authentication, @Body request: AccountSearchRequest, pageable: Pageable): AccountSearchResponse = service.search(auth, request, pageable)

    @Post()
    fun create(auth: Authentication, @Body request: AccountChangeRequest) = service.create(auth, request)

    @Put("/{id}")
    fun update(auth: Authentication, id: Long, @Body request: AccountChangeRequest) = service.update(auth, id, request)

    @Delete("/{id}")
    fun delete(auth: Authentication, id: Long) = service.delete(auth, id)

    @Post("/setup")
    fun setup(auth: Authentication, @Body request: AccountSetupRequest) = service.setup(auth, request)

    @Put("/setup/{id}")
    fun updateSetup(auth: Authentication, id: Long, @Body request: AccountSetupRequest) = service.updateSetup(auth, id, request)
}
