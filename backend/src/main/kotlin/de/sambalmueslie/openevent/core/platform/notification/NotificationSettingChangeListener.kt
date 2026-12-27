package de.sambalmueslie.openevent.core.platform.notification

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationSetting

interface NotificationSettingChangeListener : BusinessObjectChangeListener<Long, NotificationSetting>
