package de.sambalmueslie.openevent.core.base.address

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.address.api.Address

interface AddressChangeListener : BusinessObjectChangeListener<Long, Address>
