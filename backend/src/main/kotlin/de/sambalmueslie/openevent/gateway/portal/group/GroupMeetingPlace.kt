package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.address.api.Address

data class GroupMeetingPlace(
    val street: String,
    val streetNumber: String,
    val zip: String,
    val city: String,
    val additionalInfo: String,
) {
    companion object {
        fun create(address: Address) = GroupMeetingPlace(address.street, address.streetNumber, address.zip, address.city, address.additionalInfo)
    }
}
