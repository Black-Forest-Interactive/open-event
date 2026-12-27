package de.sambalmueslie.openevent.core.base.schedule.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest

interface ScheduleStorage : Storage<Long, Schedule, ScheduleChangeRequest>
