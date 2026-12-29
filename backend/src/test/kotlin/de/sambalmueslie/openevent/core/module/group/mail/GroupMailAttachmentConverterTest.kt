package de.sambalmueslie.openevent.core.module.group.mail

import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailAttachment
import de.sambalmueslie.openevent.error.InvalidRequestException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Base64

class GroupMailAttachmentConverterTest {

    private val converter = GroupMailAttachmentConverter()

    private fun file(name: String, size: Int = 3) = GroupMailAttachment(name, Base64.getEncoder().encodeToString(ByteArray(size) { 1 }))

    @Test
    fun nameAndTypeAreSafe() {
        val result = converter.convert(listOf(file("../../Grundriss\r\n \"EG\".PDF"), file("C:\\Bilder\\Saal.jpg")))
        assertEquals(listOf("Grundriss EG.PDF" to "application/pdf", "Saal.jpg" to "image/jpeg"), result.map { it.name to it.mimeType })
        assertEquals(3, result.first().data.size)
    }

    @Test
    fun limitsAreChecked() {
        val max = GroupMailAttachmentConverter.MAX_TOTAL_SIZE
        assertEquals(2, converter.convert(listOf(file("a.pdf", max - 10), file("b.pdf", 10))).size)
        assertThrows<InvalidRequestException> { converter.convert(listOf(file("a.pdf", max - 10), file("b.pdf", 11))) }
        assertThrows<InvalidRequestException> { converter.convert(List(6) { file("$it.pdf") }) }
    }

    @Test
    fun otherFilesAreRejected() {
        listOf(file("run.exe"), file("list.pdf.js"), file("page.html"), file("logo.svg"), file("all.zip"), file("noextension"), file(".pdf"), file("a.pdf", 0), GroupMailAttachment("a.pdf", "%%%"))
            .forEach { assertThrows<InvalidRequestException>(it.name) { converter.convert(listOf(it)) } }
    }
}
