package sources;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * GBL-017 US-1 — semantic audit of the provenance manifest and of the lock.
 *
 * The manifest is the single place that says *where* each internal artefact
 * comes from (repo, sub-directory, layer, mode). It is checked against the
 * version catalogue in both directions: a manifest entry must exist in the
 * catalogue, and every internal catalogue alias must have an entry. The lock is
 * checked for pinned refs only.
 *
 * Pure: files are injected as text, so the policy is unit-testable without
 * Gradle and without reading another repository (the D5-RACE lesson).
 */
public final class SourceManifestAudit {

    private static final Pattern GROUP = Pattern.compile("[a-z][a-z0-9]*(\\.[a-z0-9]+)*");
    private static final Pattern REPO = Pattern.compile("https://github\\.com/cccp-education/[a-z0-9-]+");
    private static final Pattern SHA = Pattern.compile("[0-9a-f]{40}");
    private static final Pattern TAG = Pattern.compile("v\\d+\\.\\d+\\.\\d+");
    private static final Set<String> LAYERS = Set.of("N0", "N1", "N2", "N3", "N4");
    private static final Set<String> MODES = Set.of("source", "artifact", "auto");

    private SourceManifestAudit() {}

    /** Structural and bidirectional findings of the manifest. Empty means valid. */
    public static List<String> auditManifest(SourceManifest manifest, Set<String> catalogueAliases) {
        List<String> findings = new ArrayList<>(manifest.errors());
        if (manifest.version() != SourceManifest.SUPPORTED_VERSION) {
            findings.add("manifest version must be " + SourceManifest.SUPPORTED_VERSION
                    + " (was " + manifest.version() + ")");
        }
        if (manifest.entries().isEmpty()) {
            findings.add("manifest declares no artefact");
        }
        for (Map.Entry<String, SourceManifest.Entry> entry : manifest.entries().entrySet()) {
            String alias = entry.getKey();
            SourceManifest.Entry value = entry.getValue();
            if (!GROUP.matcher(value.group()).matches()) {
                findings.add(alias + ": invalid group '" + value.group() + "'");
            }
            if (value.name().isBlank()) {
                findings.add(alias + ": blank name");
            }
            if (!LAYERS.contains(value.layer())) {
                findings.add(alias + ": layer must be one of " + LAYERS + " (was '" + value.layer() + "')");
            }
            if (!MODES.contains(value.mode())) {
                findings.add(alias + ": mode must be one of " + MODES + " (was '" + value.mode() + "')");
            }
            if (!REPO.matcher(value.repo()).matches()) {
                findings.add(alias + ": repo must be https://github.com/cccp-education/<repo> (was '"
                        + value.repo() + "')");
            }
            if (value.subdir().isBlank()
                    || value.subdir().startsWith("/")
                    || value.subdir().contains("..")
                    || value.subdir().contains("\\")) {
                findings.add(alias + ": subdir must be a relative path inside the repository (was '"
                        + value.subdir() + "')");
            }
            if (!catalogueAliases.contains(alias)) {
                findings.add(alias + ": not declared in the version catalogue [versions]");
            }
        }
        for (String alias : new TreeSet<>(catalogueAliases)) {
            if (!manifest.entries().containsKey(alias)) {
                findings.add(alias + ": internal artefact missing from sources.yml");
            }
        }
        return findings;
    }

    /** Lock findings: every entry known to the manifest, every ref pinned. */
    public static List<String> auditLock(SourceLock lock, SourceManifest manifest) {
        List<String> findings = new ArrayList<>(lock.errors());
        if (lock.version() != SourceLock.SUPPORTED_VERSION) {
            findings.add("lock version must be " + SourceLock.SUPPORTED_VERSION
                    + " (was " + lock.version() + ")");
        }
        for (Map.Entry<String, String> entry : lock.refs().entrySet()) {
            String alias = entry.getKey();
            String ref = entry.getValue();
            if (!manifest.entries().containsKey(alias)) {
                findings.add(alias + ": lock entry is not declared in sources.yml");
            }
            if (ref.isBlank()) {
                continue;
            }
            if (!SHA.matcher(ref).matches() && !TAG.matcher(ref).matches()) {
                findings.add(alias + ": ref '" + ref
                        + "' must be a 40-hex commit SHA or a vX.Y.Z tag (a branch is not reproducible)");
            }
        }
        return findings;
    }

    /**
     * Internal artefact aliases of the version catalogue: the {@code [versions]}
     * keys ending in {@code -plugin} or {@code -contracts}, plus the kernel
     * artefacts whose published name has no suffix.
     */
    public static Set<String> internalAliasesFromCatalogue(String toml) {
        Set<String> aliases = new TreeSet<>();
        boolean inVersions = false;
        for (String raw : toml.split("\n", -1)) {
            String line = raw.replace("\r", "").trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("[")) {
                inVersions = line.equals("[versions]");
                continue;
            }
            if (!inVersions) {
                continue;
            }
            int equals = line.indexOf('=');
            if (equals <= 0) {
                continue;
            }
            String key = line.substring(0, equals).trim();
            if (key.endsWith("-plugin")
                    || key.endsWith("-contracts")
                    || key.equals("video-kernel")
                    || key.equals("asciidoc-kernel")
                    || key.equals("conventions-plugin")) {
                aliases.add(key);
            }
        }
        return aliases;
    }
}
