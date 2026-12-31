package de.sambalmueslie.openevent

import com.tngtech.archunit.base.DescribedPredicate.not
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LayerTest {

    companion object {
        private const val ROOT = "de.sambalmueslie.openevent"
        private const val GATEWAY = "$ROOT.gateway.."
        private const val MODULE = "$ROOT.core.module.."
        private const val EVENT = "$ROOT.core.module.event.."
        private const val GROUP = "$ROOT.core.module.group.."
        private const val SITE = "$ROOT.core.module.site.."
        private const val EVENT_VENUE = "$ROOT.core.module.eventvenue.."
        private const val KIDS = "$ROOT.core.module.worship.kids.."
        private const val SONG = "$ROOT.core.module.worship.song.."
        private const val SERVICE = "$ROOT.core.module.worship.service.."
        private const val MUSIC = "$ROOT.core.module.worship.music.."
        private const val WORSHIP = "$ROOT.core.module.worship.."
        private const val NOTICE = "$ROOT.core.module.notice.."
        private const val BASE = "$ROOT.core.base.."
        private const val PLATFORM = "$ROOT.core.platform.."
        private const val COMMON = "$ROOT.common.."
        private const val ACCOUNT_API = "$ROOT.core.platform.account.api.."
    }

    private val withoutGenerated = ImportOption { !it.contains("/$") }
    private val classes = ClassFileImporter()
        .withImportOption(ImportOption.DoNotIncludeTests())
        .withImportOption(withoutGenerated)
        .importPackages(ROOT)

    @Test
    fun modulesDoNotKnowTheGateway() = forbid(MODULE, GATEWAY)

    @Test
    fun baseOnlyKnowsPlatform() = forbid(BASE, MODULE, GATEWAY)

    @Test
    fun platformKnowsNoBusinessObjects() = forbid(PLATFORM, BASE, MODULE, GATEWAY)

    @Test
    fun eventDoesNotKnowOtherModules() = forbid(EVENT, GROUP, SITE, EVENT_VENUE, WORSHIP)

    @Test
    fun siteDoesNotKnowOtherModules() = forbid(SITE, EVENT, GROUP, EVENT_VENUE, WORSHIP)

    @Test
    fun groupDoesNotKnowEventVenuesAndWorship() = forbid(GROUP, EVENT_VENUE, WORSHIP)

    @Test
    fun kidsDoNotKnowEventsAndSongs() = forbid(KIDS, EVENT, EVENT_VENUE, SONG, SERVICE, MUSIC)

    @Test
    fun songsOnlyKnowTheSite() = forbid(SONG, EVENT, GROUP, EVENT_VENUE, KIDS, SERVICE, MUSIC)

    @Test
    fun servicesOnlyKnowSitesAndSongs() = forbid(SERVICE, EVENT, GROUP, EVENT_VENUE, KIDS, MUSIC)

    @Test
    fun kidsMusicDoesNotKnowEventsAndServices() = forbid(MUSIC, EVENT, EVENT_VENUE, SERVICE)

    @Test
    fun eventVenuesDoNotKnowWorship() = forbid(EVENT_VENUE, WORSHIP)

    @Test
    fun noticesOnlyKnowTheSite() {
        forbid(NOTICE, EVENT, GROUP, EVENT_VENUE, WORSHIP)
        listOf(EVENT, GROUP, SITE, EVENT_VENUE, WORSHIP).forEach { forbid(it, NOTICE) }
    }

    @Test
    fun technicalPackagesDoNotKnowTheCore() {
        listOf("infrastructure", "config", "error", "api").forEach { forbid("$ROOT.$it..", PLATFORM, BASE, MODULE, GATEWAY) }
    }

    @Test
    fun commonOnlyKnowsTheAccount() {
        noClasses().that().resideInAPackage(COMMON)
            .should().dependOnClassesThat(resideInAnyPackage(PLATFORM, BASE, MODULE, GATEWAY).and(not(resideInAPackage(ACCOUNT_API))))
            .check(classes)
    }

    private fun forbid(from: String, vararg to: String) {
        noClasses().that().resideInAPackage(from).should().dependOnClassesThat().resideInAnyPackage(*to).check(classes)
    }
}
