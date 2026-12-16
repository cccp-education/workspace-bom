package sources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** GBL-017 US-1 — strict manifest/lock parsing and the bidirectional catalogue audit. */
class SourceManifestAuditTest {

    private static final String CATALOGUE =
            """
            [versions]
            agent-contracts = "0.0.136"
            codex-plugin = "0.0.12"
            codex = "ignored-here"
            some-library = "1.0.0"

            [libraries]
            agent-contracts = { module = "education.cccp:agent-contracts" }
            """;

    private static String manifest(String layer, String mode, String repo, String subdir) {
        return "version: 1\n"
                + "artifacts:\n"
                + "  agent-contracts:\n"
                + "    group: education.cccp\n"
                + "    name: agent-contracts\n"
                + "    layer: " + layer + "\n"
                + "    repo: " + repo + "\n"
                + "    subdir: " + subdir + "\n"
                + "    mode: " + mode + "\n"
                + "  codex-plugin:\n"
                + "    group: education.cccp\n"
                + "    name: codex-plugin\n"
                + "    layer: N2\n"
                + "    repo: https://github.com/cccp-education/codex-gradle\n"
                + "    subdir: codex-plugin\n"
                + "    mode: auto\n";
    }

    private static String validManifest() {
        return manifest("N0", "source", "https://github.com/cccp-education/workspace-bom", "agent-contracts");
    }

    private static List<String> audit(String text, String catalogue) {
        return SourceManifestAudit.auditManifest(
                SourceManifest.parse(text), SourceManifestAudit.internalAliasesFromCatalogue(catalogue));
    }

    @Test
    void parsesAValidManifest() {
        SourceManifest parsed = SourceManifest.parse(validManifest());

        assertTrue(parsed.errors().isEmpty(), parsed.errors().toString());
        assertEquals(1, parsed.version());
        assertEquals(2, parsed.entries().size());
        assertEquals("N0", parsed.entries().get("agent-contracts").layer());
    }

    @Test
    void refusesAVersionInsideAnEntry() {
        String text = validManifest().replace("    mode: source\n", "    mode: source\n    version: 1.0.0\n");

        assertTrue(SourceManifest.parse(text).errors().stream().anyMatch(f -> f.contains("forbidden")), text);
    }

    @Test
    void refusesAnUnknownField() {
        String text = validManifest().replace("    mode: source\n", "    mode: source\n    colour: red\n");

        assertTrue(SourceManifest.parse(text).errors().stream().anyMatch(f -> f.contains("unknown field")), text);
    }

    @Test
    void refusesAMissingRequiredField() {
        String text = validManifest().replace("    mode: source\n", "");

        assertTrue(SourceManifest.parse(text).errors().stream().anyMatch(f -> f.contains("missing required field")), text);
    }

    @Test
    void refusesADuplicateEntry() {
        String text = validManifest().replace("  codex-plugin:", "  agent-contracts:");

        assertTrue(SourceManifest.parse(text).errors().stream().anyMatch(f -> f.contains("duplicate entry")), text);
    }

    @Test
    void acceptsACoherentManifest() {
        assertEquals(List.of(), audit(validManifest(), CATALOGUE));
    }

    @Test
    void refusesAnInvalidLayer() {
        String text = manifest("N9", "source", "https://github.com/cccp-education/workspace-bom", "agent-contracts");

        assertTrue(audit(text, CATALOGUE).stream().anyMatch(f -> f.contains("layer")));
    }

    @Test
    void refusesAnInvalidMode() {
        String text = manifest("N0", "mirror", "https://github.com/cccp-education/workspace-bom", "agent-contracts");

        assertTrue(audit(text, CATALOGUE).stream().anyMatch(f -> f.contains("mode")));
    }

    @Test
    void refusesAForeignRepository() {
        String text = manifest("N0", "source", "https://github.com/someone/x", "agent-contracts");

        assertTrue(audit(text, CATALOGUE).stream().anyMatch(f -> f.contains("repo")));
    }

    @Test
    void refusesAnEscapingSubdirectory() {
        String text = manifest("N0", "source", "https://github.com/cccp-education/workspace-bom", "../x");

        assertTrue(audit(text, CATALOGUE).stream().anyMatch(f -> f.contains("subdir")));
    }

    @Test
    void refusesAnAliasAbsentFromTheCatalogue() {
        String catalogue = CATALOGUE.replace("agent-contracts = \"0.0.136\"\n", "");
        String text = validManifest().replace("  codex-plugin:", "  unknown-plugin:");

        assertTrue(audit(text, catalogue).stream().anyMatch(f -> f.contains("not declared in the version catalogue")));
    }

    @Test
    void refusesAnInternalAliasMissingFromTheManifest() {
        String text = validManifest().replace("  codex-plugin:", "  other-plugin:");

        assertTrue(audit(text, CATALOGUE).stream().anyMatch(f -> f.contains("missing from sources.yml")));
    }

    @Test
    void extractsTheInternalAliasesOfTheCatalogue() {
        Set<String> aliases = SourceManifestAudit.internalAliasesFromCatalogue(CATALOGUE);

        assertEquals(Set.of("agent-contracts", "codex-plugin"), aliases);
    }

    @Test
    void acceptsAPinnedLock() {
        SourceLock lock = SourceLock.parse(
                "version: 1\nartifacts:\n  agent-contracts:\n    ref: 0123456789abcdef0123456789abcdef01234567\n"
                        + "  codex-plugin:\n    ref: v0.0.12\n");
        SourceManifest manifest = SourceManifest.parse(validManifest());

        assertEquals(List.of(), SourceManifestAudit.auditLock(lock, manifest));
    }

    @Test
    void refusesABranchRef() {
        SourceLock lock = SourceLock.parse(
                "version: 1\nartifacts:\n  codex-plugin:\n    ref: main\n");

        assertTrue(SourceManifestAudit.auditLock(lock, SourceManifest.parse(validManifest())).stream()
                .anyMatch(f -> f.contains("not reproducible")));
    }

    @Test
    void refusesALockEntryUnknownToTheManifest() {
        SourceLock lock = SourceLock.parse(
                "version: 1\nartifacts:\n  ghost-plugin:\n    ref: v1.0.0\n");

        assertTrue(SourceManifestAudit.auditLock(lock, SourceManifest.parse(validManifest())).stream()
                .anyMatch(f -> f.contains("not declared in sources.yml")));
    }

    @Test
    void acceptsAnEmptyLock() {
        SourceLock lock = SourceLock.parse("version: 1\nartifacts: {}\n");

        assertTrue(lock.errors().isEmpty(), lock.errors().toString());
        assertEquals(List.of(), SourceManifestAudit.auditLock(lock, SourceManifest.parse(validManifest())));
    }
}
