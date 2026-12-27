package de.sambalmueslie.openevent.infrastructure.geo

interface GeoLocationResolver {
    fun get(country: String, zip: String, street: String, streetNumber: String, city: String): GeoLocation?
}
