package de.sambalmueslie.openevent.core.base.category

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.category.api.Category

interface CategoryChangeListener : BusinessObjectChangeListener<Long, Category>
