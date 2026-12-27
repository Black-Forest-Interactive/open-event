package de.sambalmueslie.openevent.core.base.audience

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.audience.api.Audience

interface AudienceChangeListener : BusinessObjectChangeListener<Long, Audience>
