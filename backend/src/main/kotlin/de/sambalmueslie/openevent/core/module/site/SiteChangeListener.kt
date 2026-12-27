package de.sambalmueslie.openevent.core.module.site

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.site.api.Site

interface SiteChangeListener : BusinessObjectChangeListener<Long, Site>
