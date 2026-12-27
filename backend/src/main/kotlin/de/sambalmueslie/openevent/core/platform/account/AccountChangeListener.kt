package de.sambalmueslie.openevent.core.platform.account

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface AccountChangeListener : BusinessObjectChangeListener<Long, Account>
