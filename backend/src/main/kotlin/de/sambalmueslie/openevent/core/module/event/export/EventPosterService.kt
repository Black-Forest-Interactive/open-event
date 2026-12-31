package de.sambalmueslie.openevent.core.module.event.export

import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.http.server.types.files.SystemFile
import jakarta.inject.Singleton
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.rendering.PDFRenderer
import org.apache.pdfbox.util.Matrix
import java.io.File
import javax.imageio.ImageIO

@Singleton
class EventPosterService(
    private val eventService: EventCrudService,
    private val flyerExporter: EventOpenPdfExporter,
    private val squareExporter: EventSquarePdfExporter,
) {

    companion object {
        private const val SQUARE_DPI = 96f
    }

    fun export(eventId: Long, account: Account, format: EventPosterFormat): SystemFile? {
        val info = eventService.getInfo(eventId, account) ?: return null
        return when (format) {
            EventPosterFormat.A4 -> flyerExporter.exportEvent(info)
            EventPosterFormat.A5 -> flyerExporter.exportEvent(info)?.file?.let { createFile(it, "$eventId-a5.pdf", ::scaleToA5) }
            EventPosterFormat.SQUARE -> squareExporter.exportEvent(info)?.file?.let { createFile(it, "$eventId.png", ::toImage) }
        }
    }

    private fun createFile(source: File, name: String, convert: (File, File) -> Unit): SystemFile {
        val target = File.createTempFile("event-poster", ".${name.substringAfterLast('.')}").apply { deleteOnExit() }
        convert(source, target)
        return SystemFile(target).attach("event-poster-$name")
    }

    private fun scaleToA5(source: File, target: File) = Loader.loadPDF(source).use { document ->
        val scale = PDRectangle.A5.width / PDRectangle.A4.width
        document.pages.forEach { page ->
            PDPageContentStream(document, page, PDPageContentStream.AppendMode.PREPEND, false).use { it.transform(Matrix.getScaleInstance(scale, scale)) }
            page.mediaBox = PDRectangle.A5
            page.cropBox = PDRectangle.A5
        }
        document.save(target)
    }

    private fun toImage(source: File, target: File) = Loader.loadPDF(source).use { document ->
        ImageIO.write(PDFRenderer(document).renderImageWithDPI(0, SQUARE_DPI), "png", target)
        Unit
    }

}
