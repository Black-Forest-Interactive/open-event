package de.sambalmueslie.openevent.core.module.event.registration

import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.platform.search.common.SearchUpdateListener

fun interface RegistrationSearchListener : SearchUpdateListener<Registration>