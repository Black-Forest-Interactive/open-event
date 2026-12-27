package de.sambalmueslie.openevent.core.platform.activity

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.platform.activity.api.Activity

interface ActivityChangeListener : BusinessObjectChangeListener<Long, Activity> {

}
