package de.sambalmueslie.openevent.core.base.channel

import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelType
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ChannelCrudServiceTest {

    private val service = ChannelCrudService(mockk())
    private val chat = ChannelChangeRequest(ChannelType.WHATSAPP, "chat", "https://chat.whatsapp.com/abc")
    private val mail = ChannelChangeRequest(ChannelType.MAIL, "mail", "mailto:group@example.com")

    @Test
    fun validRequests() {
        listOf(
            chat, mail,
            chat.copy(type = ChannelType.SIGNAL, url = "https://signal.group/#abc"),
            chat.copy(type = ChannelType.THREEMA, url = "https://threema.group/join#abc"),
            chat.copy(type = ChannelType.OTHER, url = "https://chat.example.com/room"),
        ).forEach { service.isValid(it) }
    }

    @Test
    fun invalidRequests() {
        listOf(
            chat.copy(name = " "),
            chat.copy(url = ""),
            chat.copy(url = "http://chat.whatsapp.com/abc"),
            chat.copy(url = "javascript:alert(1)"),
            chat.copy(url = "https://"),
            chat.copy(url = mail.url),
            chat.copy(url = "https://example.com/" + "a".repeat(255)),
            chat.copy(type = ChannelType.OTHER, url = "javascript:alert(1)"),
            mail.copy(url = chat.url),
            mail.copy(url = "mailto:group"),
        ).forEach { assertThrows(InvalidRequestException::class.java, { service.isValid(it) }, it.url) }
    }
}
