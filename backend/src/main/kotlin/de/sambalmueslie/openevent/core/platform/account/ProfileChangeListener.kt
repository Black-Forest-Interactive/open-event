package de.sambalmueslie.openevent.core.platform.account

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.platform.account.api.Profile

interface ProfileChangeListener : BusinessObjectChangeListener<Long, Profile>
