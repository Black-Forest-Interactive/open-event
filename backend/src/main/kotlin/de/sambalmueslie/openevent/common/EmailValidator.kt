package de.sambalmueslie.openevent.common

object EmailValidator {
    private const val MAX_LENGTH = 255
    private val regex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$".toRegex()

    fun isValid(email: String) = email.length <= MAX_LENGTH && regex.matches(email)
}
