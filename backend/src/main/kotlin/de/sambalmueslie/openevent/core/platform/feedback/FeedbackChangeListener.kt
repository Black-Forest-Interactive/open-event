package de.sambalmueslie.openevent.core.platform.feedback

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.platform.feedback.api.Feedback

interface FeedbackChangeListener : BusinessObjectChangeListener<Long, Feedback>