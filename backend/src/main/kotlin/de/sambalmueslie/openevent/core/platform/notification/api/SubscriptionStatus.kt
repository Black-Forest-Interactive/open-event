package de.sambalmueslie.openevent.core.platform.notification.api

data class SubscriptionStatus(
    val unsubscribed: List<NotificationScheme>,
    val subscribed: List<NotificationScheme>,
)
