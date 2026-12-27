package de.sambalmueslie.openevent.core.platform.account.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDate


data class Profile(
    override val id: Long,

    val email: String?,
    val phone: String?,
    val mobile: String?,

    val firstName: String,
    val lastName: String,

    val dateOfBirth: LocalDate?,
    val gender: String?,
    val profilePicture: String?,
    val website: String?,

    val language: String,

    ) : BusinessObject<Long> {


    fun getTitle(): String {
        return when {
            firstName.isNotBlank() && lastName.isNotBlank() -> "$firstName $lastName"
//            else -> name
            else -> ""
        }
    }
}
