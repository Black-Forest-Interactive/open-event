package de.sambalmueslie.openevent.gateway

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import io.micronaut.http.annotation.Controller
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RequiresModuleTest {

    companion object {
        private const val ROOT = "de.sambalmueslie.openevent"
        private const val MODULE = "$ROOT.core.module."
        private val LINKED = mapOf("eventvenue" to setOf("event", "group", "site"), "worship" to setOf("worship", "group", "site"), "notice" to setOf("notice", "site"))
    }

    private val classes = ClassFileImporter().withImportOption(ImportOption.DoNotIncludeTests()).importPackages("$ROOT.gateway")

    @Test
    fun everyPublicControllerOfAModuleIsAnnotated() {
        val controllers = classes.filter { it.isAnnotatedWith(Controller::class.java) }
            .filter { it.packageName.startsWith("$ROOT.gateway.portal.") || it.packageName.startsWith("$ROOT.gateway.external.") }
        assertTrue(controllers.size > 10)

        controllers.forEach { controller ->
            val used = classes.filter { it.packageName == controller.packageName }
                .flatMap { it.directDependenciesFromSelf }
                .map { it.targetClass.baseComponentType.packageName }
                .filter { it.startsWith(MODULE) }
                .map { it.removePrefix(MODULE).substringBefore('.') }
                .flatMap { LINKED[it] ?: setOf(it) }.toSet()
            val declared = (listOf(controller) + controller.methods)
                .flatMap { it.tryGetAnnotationOfType(RequiresModule::class.java).orElse(null)?.value?.toList().orEmpty() }.toSet()
            if (used.isEmpty()) assertEquals(emptySet<String>(), declared, controller.name)
            else assertTrue(declared.isNotEmpty() && used.containsAll(declared), "${controller.name} uses $used but requires $declared")
            if (controller.packageName.substringAfterLast('.') in setOf("kids", "song", "worship")) assertTrue("worship" in declared, controller.name)
        }
    }
}
