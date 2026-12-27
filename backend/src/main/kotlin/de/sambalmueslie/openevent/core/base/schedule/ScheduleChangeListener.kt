package de.sambalmueslie.openevent.core.base.schedule

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule

interface ScheduleChangeListener : BusinessObjectChangeListener<Long, Schedule> {
}