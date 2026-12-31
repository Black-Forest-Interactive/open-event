package de.sambalmueslie.openevent.core.module.notice.api

enum class NoticePriceType(val amountRequired: Boolean) {
    FREE(false), FIXED(true), NEGOTIABLE(true), EXCHANGE(false)
}
