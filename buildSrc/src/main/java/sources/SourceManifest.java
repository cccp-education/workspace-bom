package sources;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GBL-017 D2 — strict parser for {@code sources.yml}, the provenance manifest of
 * the internal artefacts.
 *
 * The file is a deliberately restricted YAML subset (two-space entry, four-space
 * fields, scalar values only). Anything else is an error: a manifest that can be
 * half-understood is worse than no manifest. A {@code version} field inside an
 * entry is refused — versions live in the version catalogue, never here.
 *
 * Pure: no Gradle type, so it is unit-testable and configuration-cache safe.
 */
public final class SourceManifest {

    public static final int SUPPORTED_VERSION = 1;

    public static final class Entry {
        private final String alias;
        private final String group;
        private final String name;
        private final String layer;
        private final String repo;
        private final String subdir;
        private final String mode;

        Entry(
                String alias,
                String group,
                String name,
                String layer,
                String repo,
                String subdir,
                String mode) {
            this.alias = alias;
            this.group = group;
            this.name = name;
            this.layer = layer;
            this.repo = repo;
            this.subdir = subdir;
            this.mode = mode;
        }

        public String alias() {
            return alias;
        }

        public String group() {
            return group;
        }

        public String name() {
            return name;
        }

        public String layer() {
            return layer;
        }

        public String repo() {
            return repo;
        }

        public String subdir() {
            return subdir;
        }

        public String mode() {
            return mode;
        }
    }

    private final int version;
    private final Map<String, Entry> entries;
    private final List<String> errors;

    private SourceManifest(int version, Map<String, Entry> entries, List<String> errors) {
        this.version = version;
        this.entries = Collections.unmodifiableMap(entries);
        this.errors = Collections.unmodifiableList(errors);
    }

    public int version() {
        return version;
    }

    public Map<String, Entry> entries() {
        return entries;
    }

    public List<String> errors() {
        return errors;
    }

    public static SourceManifest parse(String text) {
        int version = -1;
        Map<String, Entry> entries = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        String current = null;
        Map<String, String> fields = new LinkedHashMap<>();
        boolean inArtifacts = false;

        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            int lineNumber = i + 1;
            String line = lines[i].replace("\r", "");
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            if (!inArtifacts) {
                if (trimmed.startsWith("version:")) {
                    version = parseInt(lineNumber, trimmed.substring("version:".length()).trim(), errors);
                } else if (trimmed.equals("artifacts:")) {
                    inArtifacts = true;
                } else {
                    errors.add("line " + lineNumber + ": expected 'version:' or 'artifacts:' at top level");
                }
                continue;
            }
            if (line.startsWith("    ")) {
                if (current == null) {
                    errors.add("line " + lineNumber + ": field '" + trimmed + "' without an entry");
                    continue;
                }
                int colon = trimmed.indexOf(':');
                if (colon <= 0) {
                    errors.add("line " + lineNumber + ": field must be 'key: value'");
                    continue;
                }
                String key = trimmed.substring(0, colon).trim();
                String value = trimmed.substring(colon + 1).trim();
                if (key.equals("version")) {
                    errors.add("line " + lineNumber
                            + ": 'version' is forbidden in a manifest entry (GBL-017 D2: the catalogue owns versions)");
                    continue;
                }
                if (fields.put(key, value) != null) {
                    errors.add("line " + lineNumber + ": duplicate field '" + key + "'");
                }
            } else if (line.startsWith("  ")) {
                flush(current, fields, entries, errors);
                if (!trimmed.endsWith(":")) {
                    errors.add("line " + lineNumber + ": entry must be 'alias:' (got '" + trimmed + "')");
                    current = null;
                } else {
                    current = trimmed.substring(0, trimmed.length() - 1).trim();
                    if (current.isEmpty()) {
                        errors.add("line " + lineNumber + ": blank entry alias");
                        current = null;
                    } else if (entries.containsKey(current)) {
                        errors.add("line " + lineNumber + ": duplicate entry '" + current + "'");
                        current = null;
                    }
                }
                fields = new LinkedHashMap<>();
            } else {
                errors.add("line " + lineNumber + ": indentation must be 2 spaces (entry) or 4 spaces (field)");
            }
        }
        flush(current, fields, entries, errors);

        if (version < 0) {
            errors.add("missing top-level 'version:'");
        }
        if (!inArtifacts) {
            errors.add("missing top-level 'artifacts:'");
        }
        return new SourceManifest(version, entries, errors);
    }

    private static int parseInt(int lineNumber, String value, List<String> errors) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            errors.add("line " + lineNumber + ": version must be an integer (was '" + value + "')");
            return -1;
        }
    }

    private static void flush(
            String alias, Map<String, String> fields, Map<String, Entry> entries, List<String> errors) {
        if (alias == null) {
            return;
        }
        for (String required : REQUIRED_FIELDS) {
            if (!fields.containsKey(required) || fields.get(required).isEmpty()) {
                errors.add(alias + ": missing required field '" + required + "'");
            }
        }
        for (String key : fields.keySet()) {
            if (!REQUIRED_FIELDS.contains(key)) {
                errors.add(alias + ": unknown field '" + key + "'");
            }
        }
        if (entries.containsKey(alias)) {
            return;
        }
        entries.put(
                alias,
                new Entry(
                        alias,
                        fields.getOrDefault("group", ""),
                        fields.getOrDefault("name", ""),
                        fields.getOrDefault("layer", ""),
                        fields.getOrDefault("repo", ""),
                        fields.getOrDefault("subdir", ""),
                        fields.getOrDefault("mode", "")));
    }

    private static final List<String> REQUIRED_FIELDS =
            List.of("group", "name", "layer", "repo", "subdir", "mode");
}
