package de.sambalmueslie.openevent.core.module.event.export

import com.google.zxing.BarcodeFormat
import com.google.zxing.client.j2se.MatrixToImageWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder
import com.openhtmltopdf.svgsupport.BatikSVGDrawer
import org.apache.velocity.VelocityContext
import org.apache.velocity.app.VelocityEngine
import java.io.ByteArrayOutputStream
import java.io.StringWriter
import java.util.Base64
import javax.imageio.ImageIO

object PdfRenderer {
    private const val FONT_FAMILY = "Liberation Sans"
    private const val QR_CODE_SIZE = 250

    private val engine = VelocityEngine().apply {
        setProperty("resource.loader", "class")
        setProperty("class.resource.loader.class", "org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader")
        init()
    }

    fun createContent(template: String, properties: Map<String, Any>): String {
        val writer = StringWriter()
        engine.getTemplate(template, "UTF-8").merge(VelocityContext(properties), writer)
        return PdfTextSanitizer.sanitize(writer.toString())
    }

    fun render(content: String): ByteArray = ByteArrayOutputStream().use { out ->
        PdfRendererBuilder()
            .useSVGDrawer(BatikSVGDrawer())
            .useFont({ fontStream("LiberationSans-Regular.ttf") }, FONT_FAMILY, 400, FontStyle.NORMAL, true)
            .useFont({ fontStream("LiberationSans-Bold.ttf") }, FONT_FAMILY, 700, FontStyle.NORMAL, true)
            .useFont({ fontStream("LiberationSans-Italic.ttf") }, FONT_FAMILY, 400, FontStyle.ITALIC, true)
            .useFont({ fontStream("LiberationSans-BoldItalic.ttf") }, FONT_FAMILY, 700, FontStyle.ITALIC, true)
            .withHtmlContent(content, "about:blank")
            .toStream(out)
            .run()
        out.toByteArray()
    }

    fun createQrCode(text: String, size: Int = QR_CODE_SIZE): String = ByteArrayOutputStream().use { out ->
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
        ImageIO.write(MatrixToImageWriter.toBufferedImage(matrix), "png", out)
        Base64.getEncoder().encodeToString(out.toByteArray())
    }

    private fun fontStream(name: String) = javaClass.getResourceAsStream("/fonts/$name")
        ?: throw IllegalStateException("Font /fonts/$name not found on classpath")
}
