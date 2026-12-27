package de.sambalmueslie.openevent.core.platform.account

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.platform.account.api.Preferences

interface PreferencesChangeListener : BusinessObjectChangeListener<Long, Preferences>
