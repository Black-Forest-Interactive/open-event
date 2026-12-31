package de.sambalmueslie.openevent.core.module.notice.db

import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.module.notice.api.NoticeCategory
import de.sambalmueslie.openevent.core.module.notice.api.NoticeKind
import de.sambalmueslie.openevent.core.module.notice.api.NoticePriceType
import de.sambalmueslie.openevent.core.module.notice.api.NoticeStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "Notice")
@Table(name = "notice")
data class NoticeData(
    @Id @GeneratedValue var id: Long,
    @Column val accountId: Long,
    @Column val siteId: Long,
    @Column @Enumerated(EnumType.STRING) val kind: NoticeKind,
    @Column @Enumerated(EnumType.STRING) val category: NoticeCategory,
    @Column val title: String,
    @Column val description: String,
    @Column @Enumerated(EnumType.STRING) val priceType: NoticePriceType?,
    @Column val price: Int?,
    @Column val place: String,
    @Column val phone: String,
    @Column @Enumerated(EnumType.STRING) val status: NoticeStatus,
    @Column val reason: String,
    @Column val published: LocalDateTime?,
    @Column val expires: LocalDateTime?,
    @Column val created: LocalDateTime,
    @Column val updated: LocalDateTime? = null,
) {
    fun convert() = Notice(id, accountId, siteId, kind, category, title, description, priceType, price, place, phone, status, reason, created, published, expires)
}
