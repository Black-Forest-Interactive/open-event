package de.sambalmueslie.openevent.infrastructure.keycloak

import io.micronaut.http.HttpHeaders.AUTHORIZATION
import io.micronaut.http.HttpResponse
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Delete
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Header
import io.micronaut.http.annotation.Post
import io.micronaut.http.annotation.Produces
import io.micronaut.http.annotation.Put
import io.micronaut.http.client.annotation.Client

@Client("\${keycloak.url:`http://localhost`}")
interface KeycloakClient {

    @Post("/realms/{realm}/protocol/openid-connect/token")
    @Produces(MediaType.APPLICATION_FORM_URLENCODED)
    fun getToken(realm: String, @Body request: Map<String, String>): Map<String, Any?>

    @Get("/admin/realms/{realm}/users/{id}")
    fun getUser(@Header(AUTHORIZATION) token: String, realm: String, id: String): Map<String, Any?>?

    @Put("/admin/realms/{realm}/users/{id}")
    fun updateUser(@Header(AUTHORIZATION) token: String, realm: String, id: String, @Body user: Map<String, Any?>): HttpResponse<Any>

    @Get("/admin/realms/{realm}/users/{id}/groups?briefRepresentation=false")
    fun getUserGroups(@Header(AUTHORIZATION) token: String, realm: String, id: String): List<Map<String, Any?>>

    @Put("/admin/realms/{realm}/users/{id}/groups/{groupId}")
    fun addGroup(@Header(AUTHORIZATION) token: String, realm: String, id: String, groupId: String): HttpResponse<Any>

    @Delete("/admin/realms/{realm}/users/{id}/groups/{groupId}")
    fun removeGroup(@Header(AUTHORIZATION) token: String, realm: String, id: String, groupId: String): HttpResponse<Any>

    @Get("/admin/realms/{realm}/users/{id}/role-mappings/realm/composite")
    fun getRoles(@Header(AUTHORIZATION) token: String, realm: String, id: String): List<Map<String, Any?>>

    @Get("/admin/realms/{realm}/group-by-path/{+path}")
    fun getGroup(@Header(AUTHORIZATION) token: String, realm: String, path: String): Map<String, Any?>?

    @Put("/admin/realms/{realm}/users/{id}/send-verify-email")
    fun sendVerification(@Header(AUTHORIZATION) token: String, realm: String, id: String): HttpResponse<Any>

    @Put("/admin/realms/{realm}/users/{id}/execute-actions-email")
    fun sendActions(@Header(AUTHORIZATION) token: String, realm: String, id: String, @Body actions: List<String>): HttpResponse<Any>

    @Post("/admin/realms/{realm}/users/{id}/logout")
    fun logout(@Header(AUTHORIZATION) token: String, realm: String, id: String): HttpResponse<Any>
}
