package de.sambalmueslie.openevent.error

import io.micronaut.context.annotation.Requires
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Produces
import io.micronaut.http.hateoas.JsonError
import io.micronaut.http.server.exceptions.ExceptionHandler
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Produces
@Singleton
@Requires(classes = [InvalidRequestException::class, ExceptionHandler::class])
class InvalidRequestExceptionHandler : ExceptionHandler<InvalidRequestException, HttpResponse<JsonError>> {

    companion object {
        private val logger = LoggerFactory.getLogger(InvalidRequestExceptionHandler::class.java)
    }

    override fun handle(request: HttpRequest<*>, exception: InvalidRequestException): HttpResponse<JsonError> {
        logger.warn("Invalid request: ${exception.message}")
        return HttpResponse.badRequest(JsonError(exception.message ?: "Invalid request"))
    }
}
