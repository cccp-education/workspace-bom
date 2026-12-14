package contracts.catalog

import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * MEM-CAT-1 — Garde anti split-brain toml↔platform (D10/D11a).
 *
 * Le toml `gradle/libs.versions.toml` est la source unique de vérité des versions.
 * La platform (root build.gradle.kts) doit consommer le toml via `libs.*` — jamais
 * hardcoder.
 *
 * Les assertions sont **dérivées** du toml : aucune version de release n'est
 * épinglée en dur, donc une nouvelle release ne casse plus ce test. La cohérence
 * de publication est couverte ailleurs : `CrossBoroughPins` (pins ≤ catalogue) et
 * `verifyCatalogueChannels` (projection JitPack↔Central).
 */
class PlatformCatalogAlignmentTest {
    private val repoRoot: File by lazy {
        sequenceOf(File(".."), File("."))
            .map { it.resolve("gradle/libs.versions.toml") }
            .firstOrNull { it.exists() }
            ?.let { it.parentFile.parentFile }
            ?: error("libs.versions.toml introuvable depuis ${File(".").absolutePath}")
    }

    private val tomlVersions: Map<String, String> by lazy {
        parseVersions(repoRoot.resolve("gradle/libs.versions.toml").readText())
    }

    private val platformScript: String by lazy {
        repoRoot.resolve("build.gradle.kts").readText()
    }

    @Test
    fun `toml workspace-bom is a release derived by the platform`() {
        val version = tomlVersions["workspace-bom"]
        assertTrue(
            version != null && SEMVER.matches(version),
            "workspace-bom doit être une version release (pas de pin en dur) : $version",
        )
        assertTrue(
            platformScript.contains("version = libs.versions.workspace.bom.get()"),
            "la version BOM doit être dérivée du toml (libs.versions.workspace.bom)",
        )
    }

    @Test
    fun `platform does not hardcode education cccp artifacts`() {
        val hardcoded =
            Regex("""api\("education\.cccp:[^"]+:[^"]+"\)""")
                .findAll(platformScript)
                .map { it.value }
                .toList()
        assertTrue(
            hardcoded.isEmpty(),
            "artefacts education.cccp hardcodés dans la platform (doivent passer par libs.*): $hardcoded",
        )
    }

    @Test
    fun `all contracts share one release version`() {
        // CNV-17 (D5) — JitPack relabelle tous les modules à la version du tag :
        // tous les contrats portent la même version. Le nombre n'est pas épinglé :
        // il est dérivé du toml (source unique).
        val contracts = tomlVersions.filterKeys { it.endsWith("-contracts") }
        assertTrue(contracts.isNotEmpty(), "aucun contrat `*-contracts` dans le toml")
        val distinct = contracts.values.toSet()
        assertEquals(
            1,
            distinct.size,
            "les contrats doivent partager une seule version de tag (CNV-17 D5) : $contracts",
        )
        assertTrue(
            SEMVER.matches(distinct.single()),
            "version de contrats non semver : ${distinct.single()}",
        )
    }

    @Test
    fun `all plugin versions are non blank and semver like`() {
        // La liste est dérivée du toml (`*-plugin`) : aucune version ni aucun nom
        // de plugin n'est épinglé, une nouvelle release n'exige aucune édition.
        val plugins = tomlVersions.filterKeys { it.endsWith("-plugin") }
        assertTrue(plugins.isNotEmpty(), "aucun `*-plugin` dans le toml")
        plugins.forEach { (key, version) ->
            assertTrue(version.isNotBlank(), "$key doit avoir une version dans le toml")
            assertTrue(SEMVER.matches(version), "$key=$version doit être semver")
        }
    }

    @Test
    fun `epub3 is consumed through the catalog`() {
        val version = tomlVersions["asciidoctorj-epub3"]
        assertTrue(
            version != null && SEMVER.matches(version),
            "asciidoctorj-epub3 doit être déclaré en semver : $version",
        )
        assertTrue(
            platformScript.contains("api(libs.asciidoctorj.epub3)"),
            "la platform doit consommer asciidoctorj-epub3 via le toml",
        )
    }

    private fun parseVersions(content: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        var inVersions = false
        content.lines().forEach { raw ->
            val line = raw.substringBefore('#').trim()
            when {
                line == "[versions]" -> inVersions = true
                line.startsWith("[") -> inVersions = false
                inVersions && '=' in line -> {
                    val (key, value) = line.split('=', limit = 2)
                    val cleaned = value.trim().trim('"')
                    if (cleaned.isNotEmpty()) result[key.trim()] = cleaned
                }
            }
        }
        return result
    }

    private companion object {
        /** Release version, with the optional JitPack `v` tag prefix (`v0.0.4`). */
        val SEMVER = Regex("""[vV]?\d+\.\d+\.\d+""")
    }
}
