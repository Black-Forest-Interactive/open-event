package de.sambalmueslie.openevent.gateway.portal.worship

import de.sambalmueslie.openevent.core.module.event.export.PdfRenderer
import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPlan
import jakarta.inject.Singleton
import org.apache.velocity.tools.generic.EscapeTool
import java.time.format.DateTimeFormatter
import java.util.*

@Singleton
class WorshipPdfExporter {

    companion object {
        private const val TEMPLATE = "templates/worship-plan-v1.vm"
        private val DAY = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMAN)
        private val TIME = DateTimeFormatter.ofPattern("HH:mm")
    }

    fun getFileName(worship: Worship) = "${worship.start.toLocalDate()}-ablauf-${worship.id}.pdf"

    fun export(plan: WorshipPlan): ByteArray {
        val worship = plan.worship
        val (preparation, program) = plan.entries.partition { it.item.start != null }
        val facts = listOf("Thema" to worship.theme, "Besonderes" to worship.special, "Opfer" to worship.offering) + plan.people.map { it.task to plan.names[it.id].orEmpty() }
        val properties = mapOf(
            "esc" to EscapeTool(),
            "timeFormat" to TIME,
            "title" to worship.title,
            "date" to "${worship.start.format(DAY)}, ${worship.start.format(TIME)} Uhr",
            "facts" to facts.filter { it.second.isNotBlank() },
            "preparation" to preparation,
            "program" to program,
            "finish" to plan.finish.format(TIME),
            "minutes" to plan.minutes,
        )
        return PdfRenderer.render(PdfRenderer.createContent(TEMPLATE, properties))
    }
}
