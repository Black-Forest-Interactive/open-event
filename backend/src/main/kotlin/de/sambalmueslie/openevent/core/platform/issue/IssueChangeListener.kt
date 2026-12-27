package de.sambalmueslie.openevent.core.platform.issue

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.platform.issue.api.Issue

interface IssueChangeListener : BusinessObjectChangeListener<Long, Issue>
