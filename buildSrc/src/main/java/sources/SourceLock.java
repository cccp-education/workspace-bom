package sources;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GBL-017 D3 — strict parser for {@code sources.lock.yml}, the resolution lock.
 *
 * <pre>
 * version: 1
 * artifacts:
 *   alias:
 *     ref: &lt;40-hex-sha | vX.Y.Z&gt;
 * </pre>
 *
 * A ref is a commit SHA or an annotated tag, never a branch: a branch makes the
 * integration non-reproducible and races with the parallel sessions.
 */
public final class SourceLock {

    public static final int SUPPORTED_VERSION = 1;

    private final int version;
    private final Map<String, String> refs;
    private final List<String> errors;

    private SourceLock(int version, Map<String, String> refs, List<String> errors) {
        this.version = version;
        this.refs = Collections.unmodifiableMap(refs);
        this.errors = Collections.unmodifiableList(errors);
    }

    public int version() {
        return version;
    }

    public Map<String, String> refs() {
        return refs;
    }

    public List<String> errors() {
        return errors;
    }

    public static SourceLock parse(String text) {
        int version = -1;
        Map<String, String> refs = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        String current = null;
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
                    String value = trimmed.substring("version:".length()).trim();
                    try {
                        version = Integer.parseInt(value);
                    } catch (NumberFormatException e) {
                        errors.add("line " + lineNumber + ": version must be an integer (was '" + value + "')");
                    }
                } else if (trimmed.equals("artifacts: {}") || trimmed.equals("artifacts:")) {
                    inArtifacts = true;
                } else {
                    errors.add("line " + lineNumber + ": expected 'version:', 'artifacts:' or 'artifacts: {}'");
                }
                continue;
            }
            if (line.startsWith("    ")) {
                if (current == null) {
                    errors.add("line " + lineNumber + ": 'ref' without an entry");
                    continue;
                }
                int colon = trimmed.indexOf(':');
                if (colon <= 0) {
                    errors.add("line " + lineNumber + ": field must be 'ref: value'");
                    continue;
                }
                if (!trimmed.substring(0, colon).trim().equals("ref")) {
                    errors.add("line " + lineNumber + ": only 'ref' is allowed in a lock entry");
                    continue;
                }
                refs.put(current, trimmed.substring(colon + 1).trim());
            } else if (line.startsWith("  ")) {
                if (!trimmed.endsWith(":")) {
                    errors.add("line " + lineNumber + ": entry must be 'alias:' (got '" + trimmed + "')");
                    current = null;
                } else {
                    current = trimmed.substring(0, trimmed.length() - 1).trim();
                    refs.putIfAbsent(current, "");
                }
            } else {
                errors.add("line " + lineNumber + ": indentation must be 2 spaces (entry) or 4 spaces (ref)");
            }
        }
        for (Map.Entry<String, String> entry : refs.entrySet()) {
            if (entry.getValue().isEmpty()) {
                errors.add(entry.getKey() + ": missing 'ref'");
            }
        }
        if (version < 0) {
            errors.add("missing top-level 'version:'");
        }
        if (!inArtifacts) {
            errors.add("missing top-level 'artifacts:'");
        }
        return new SourceLock(version, refs, errors);
    }
}
