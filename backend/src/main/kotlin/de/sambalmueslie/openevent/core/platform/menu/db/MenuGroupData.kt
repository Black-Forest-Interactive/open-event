package de.sambalmueslie.openevent.core.platform.menu.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "MenuGroup")
@Table(name = "menu_group")
data class MenuGroupData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,
    @Column @Enumerated(EnumType.STRING) var app: MenuApp,
    @Column var key: String?,
    @Column var title: String,
    @Column var position: Int,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    fun update(title: String, position: Int, timestamp: LocalDateTime): MenuGroupData {
        this.title = title
        this.position = position
        updated = timestamp
        return this
    }
}
