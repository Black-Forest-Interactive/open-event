package de.sambalmueslie.openevent.core.module.worship.service

import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPlan
import jakarta.inject.Singleton
import org.apache.poi.ss.usermodel.BorderStyle
import org.apache.poi.ss.usermodel.CellStyle
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.HorizontalAlignment
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.VerticalAlignment
import org.apache.poi.xssf.usermodel.XSSFSheet
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.ByteArrayOutputStream
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Singleton
class WorshipExcelExporter {

    companion object {
        const val MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        private const val MINUTES_PER_DAY = 1440.0
        private val DAY = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMAN)
        private val HEADER = listOf("Zeit", "Programmpunkt", "Wer", "Notizen", "Technik", "Min")
        private val WIDTHS = listOf(9, 48, 24, 30, 12, 9)
    }

    private class Styles(workbook: XSSFWorkbook) {
        private val bold = workbook.createFont().apply { bold = true }
        private val large = workbook.createFont().apply {
            bold = true
            fontHeightInPoints = 14
        }
        private val timeFormat = workbook.createDataFormat().getFormat("[h]:mm")
        val title: CellStyle = workbook.createCellStyle().apply { setFont(large) }
        val label: CellStyle = workbook.createCellStyle().apply { setFont(bold) }
        val header: CellStyle = workbook.createCellStyle().apply {
            setFont(bold)
            borderBottom = BorderStyle.THIN
            fillForegroundColor = IndexedColors.GREY_25_PERCENT.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
        }
        val text: CellStyle = workbook.createCellStyle().apply {
            wrapText = true
            verticalAlignment = VerticalAlignment.TOP
        }
        val time: CellStyle = workbook.createCellStyle().apply {
            dataFormat = timeFormat
            alignment = HorizontalAlignment.LEFT
            verticalAlignment = VerticalAlignment.TOP
        }
        val total: CellStyle = workbook.createCellStyle().apply {
            setFont(bold)
            dataFormat = timeFormat
            alignment = HorizontalAlignment.LEFT
            borderTop = BorderStyle.THIN
        }
    }

    fun getFileName(worship: Worship) = "${worship.start.toLocalDate()}-minutenprogramm-${worship.id}.xlsx"

    fun export(plan: WorshipPlan): ByteArray {
        XSSFWorkbook().use { workbook ->
            val styles = Styles(workbook)
            writeProgram(workbook.createSheet("Minutenprogramm"), styles, plan)
            writeData(workbook.createSheet("Daten"), styles, plan)
            return ByteArrayOutputStream().also { workbook.write(it) }.toByteArray()
        }
    }

    private fun writeProgram(sheet: XSSFSheet, styles: Styles, plan: WorshipPlan) {
        WIDTHS.forEachIndexed { index, width -> sheet.setColumnWidth(index, width * 256) }
        sheet.fitToPage = true
        sheet.printSetup.landscape = true
        sheet.printSetup.fitHeight = 0
        val worship = plan.worship
        var index = 0
        sheet.createRow(index++).apply {
            text(0, "Minutenprogramm ${worship.title}", styles.title)
            text(3, worship.start.format(DAY), styles.label)
        }
        sheet.createRow(index++).text(0, "Thema: ${worship.theme}", styles.label)
        sheet.createRow(index++).apply {
            text(0, "Besonderes: ${worship.special}", styles.label)
            text(3, "Opfer: ${worship.offering}", styles.label)
        }
        index++
        val (preparation, program) = plan.entries.partition { it.item.start != null }
        preparation.forEach { entry ->
            sheet.createRow(index++).apply {
                time(0, entry.time, styles.time)
                listOf(entry.title, entry.who, entry.item.note, entry.item.technique).forEachIndexed { column, value -> text(column + 1, value, styles.text) }
            }
        }
        if (preparation.isNotEmpty()) index++
        sheet.createRow(index++).apply { HEADER.forEachIndexed { column, value -> text(column, value, styles.header) } }
        program.forEach { entry ->
            sheet.createRow(index++).apply {
                time(0, entry.time, styles.time)
                val title = if (entry.song == null) entry.title else "Lied: ${entry.title}"
                listOf(title, entry.who, entry.item.note, entry.item.technique).forEachIndexed { column, value -> text(column + 1, value, styles.text) }
                entry.item.minutes?.let { minutes(5, it, styles.time) }
            }
        }
        sheet.createRow(index).apply {
            (1..4).forEach { text(it, "", styles.total) }
            time(0, plan.finish.toLocalTime(), styles.total)
            minutes(5, plan.minutes, styles.total)
        }
    }

    private fun writeData(sheet: XSSFSheet, styles: Styles, plan: WorshipPlan) {
        sheet.setColumnWidth(0, 24 * 256)
        sheet.setColumnWidth(1, 48 * 256)
        val worship = plan.worship
        val values = listOf("Veranstaltung" to worship.title, "Datum" to worship.start.format(DAY), "Thema" to worship.theme)
        values.forEachIndexed { index, (label, value) -> writeLine(sheet.createRow(index), styles, label, value) }
        sheet.createRow(values.size).apply {
            text(0, "Startzeit", styles.label)
            time(1, worship.start.toLocalTime(), styles.time)
        }
        plan.people.forEachIndexed { index, person -> writeLine(sheet.createRow(values.size + 1 + index), styles, person.task, plan.names[person.id].orEmpty()) }
    }

    private fun writeLine(row: Row, styles: Styles, label: String, value: String) {
        row.text(0, label, styles.label)
        row.text(1, value, styles.text)
    }

    private fun Row.text(column: Int, value: String, style: CellStyle) = createCell(column).run {
        setCellValue(value)
        cellStyle = style
    }

    private fun Row.time(column: Int, value: LocalTime, style: CellStyle) = minutes(column, value.toSecondOfDay() / 60, style)

    private fun Row.minutes(column: Int, value: Int, style: CellStyle) = createCell(column).run {
        setCellValue(value / MINUTES_PER_DAY)
        cellStyle = style
    }
}
