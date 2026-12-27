package de.sambalmueslie.openevent.core.platform.menu.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "MenuItem")
@Table(name = "menu_item")
data class MenuItemData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,
    @Column @Enumerated(EnumType.STRING) var app: MenuApp,
    @Column var key: String,
    @Column var groupId: Long,
    @Column var position: Int,
    @Column var visible: Boolean,
    @Column var tab: Boolean,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    fun update(groupId: Long, position: Int, visible: Boolean, tab: Boolean, timestamp: LocalDateTime): MenuItemData {
        this.groupId = groupId
        this.position = position
        this.visible = visible
        this.tab = tab
        updated = timestamp
        return this
    }
}
