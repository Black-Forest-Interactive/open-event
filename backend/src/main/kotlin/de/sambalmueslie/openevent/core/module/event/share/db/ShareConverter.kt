package de.sambalmueslie.openevent.core.module.event.share.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.module.event.share.api.Share
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class ShareConverter() : DataObjectConverter<Share, ShareData> {
    override fun convert(obj: ShareData): Share {
        return obj.convert()
    }

    override fun convert(objs: List<ShareData>): List<Share> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<ShareData>): Page<Share> {
        return page.map { convert(it) }
    }

}