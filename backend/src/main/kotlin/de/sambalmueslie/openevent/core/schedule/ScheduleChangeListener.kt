package de.sambalmueslie.openevent.core.schedule

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.schedule.api.Schedule

interface ScheduleChangeListener : BusinessObjectChangeListener<Long, Schedule> {
}