package de.sambalmueslie.openevent.core.schedule.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.schedule.api.Schedule
import de.sambalmueslie.openevent.core.schedule.api.ScheduleChangeRequest

interface ScheduleStorage : Storage<Long, Schedule, ScheduleChangeRequest>
