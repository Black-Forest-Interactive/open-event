package de.sambalmueslie.openevent.core.base.permission

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet

interface PermissionSetChangeListener : BusinessObjectChangeListener<Long, PermissionSet> {
}
