package catalogue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GBL-014-3 — pure projection between the JitPack version catalogue and the
 * Central version catalogue. No Gradle type is referenced, so the tasks that
 * call it stay configuration-cache safe.
 */
public final class CatalogueProjection {
    private static final Pattern MODULE_LINE =
            Pattern.compile(
                    "^(\\s*[A-Za-z0-9_.-]+\\s*=\\s*\\{\\s*module\\s*=\\s*)\"([^\"]+)\"(.*)$",
                    Pattern.MULTILINE);
    private static final Pattern VERSION_LINE =
            Pattern.compile(
                    "^(\\s*[A-Za-z0-9_.-]+\\s*=\\s*)\"v(\\d[^\"]*)\"(\\s*)$",
                    Pattern.MULTILINE);

    private CatalogueProjection() {}

    /** The Central projection of the JitPack catalogue. */
    public static String project(String text) {
        String versions =
                transformSection(
                        text,
                        "versions",
                        line -> replaceAll(line, VERSION_LINE,
                                m -> m.group(1) + "\"" + m.group(2) + "\"" + m.group(3)));
        return transformSection(
                versions,
                "libraries",
                line -> replaceAll(line, MODULE_LINE,
                        m -> m.group(1) + "\"" + centralCoordinate(m.group(2)) + "\"" + m.group(3)));
    }

    /** Every `module = "group:artifact"` coordinate, in file order. */
    public static List<String> moduleCoordinates(String text) {
        List<String> coordinates = new ArrayList<>();
        Matcher matcher = MODULE_LINE.matcher(text);
        while (matcher.find()) {
            coordinates.add(matcher.group(2));
        }
        return coordinates;
    }

    /** The lines of one `[section]`, up to the next section header. */
    public static String sectionText(String text, String section) {
        String[] lines = text.split("\n", -1);
        List<String> sectionLines = new ArrayList<>();
        boolean inside = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (!inside) {
                if (trimmed.equals("[" + section + "]")) {
                    inside = true;
                }
                continue;
            }
            if (trimmed.startsWith("[")) {
                break;
            }
            sectionLines.add(line);
        }
        return String.join("\n", sectionLines);
    }

    /** Drift and coordinate-mixing findings between the two catalogue projections. */
    public static List<String> findings(String jitpackText, String centralText) {
        List<String> findings = new ArrayList<>();
        if (!project(jitpackText).equals(centralText)) {
            findings.add(
                    "gradle/central/libs.versions.toml drifts from gradle/libs.versions.toml "
                            + "(run ./gradlew generateCentralCatalogue)");
        }
        for (String coordinate : moduleCoordinates(jitpackText)) {
            if (coordinate.startsWith("education.cccp")) {
                findings.add("JitPack catalogue contains a Central coordinate: " + coordinate);
            }
        }
        for (String coordinate : moduleCoordinates(centralText)) {
            if (coordinate.startsWith("com.github.cccp-education")) {
                findings.add("Central catalogue contains a JitPack coordinate: " + coordinate);
            }
        }
        if (!sectionText(project(jitpackText), "versions").equals(sectionText(centralText, "versions"))) {
            findings.add("the [versions] blocks of the two catalogues differ (single source violated)");
        }
        return findings;
    }

    private interface LineTransform {
        String apply(String line);
    }

    private interface MatchTransform {
        String apply(Matcher matcher);
    }

    private static String transformSection(String text, String section, LineTransform transform) {
        String[] lines = text.split("\n", -1);
        boolean inside = false;
        for (int index = 0; index < lines.length; index++) {
            String trimmed = lines[index].trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                inside = trimmed.equals("[" + section + "]");
                continue;
            }
            if (inside && !trimmed.isEmpty() && !trimmed.startsWith("#")) {
                lines[index] = transform.apply(lines[index]);
            }
        }
        return String.join("\n", lines);
    }

    private static String replaceAll(String line, Pattern pattern, MatchTransform transform) {
        Matcher matcher = pattern.matcher(line);
        if (!matcher.find()) {
            return line;
        }
        StringBuilder builder = new StringBuilder();
        do {
            matcher.appendReplacement(builder, Matcher.quoteReplacement(transform.apply(matcher)));
        } while (matcher.find());
        matcher.appendTail(builder);
        return builder.toString();
    }

    private static String centralCoordinate(String coordinate) {
        String[] parts = coordinate.split(":");
        if (parts.length < 2) {
            return coordinate;
        }
        String group = parts[0];
        String artifact = parts[1];
        if (!group.startsWith("com.github.cccp-education")) {
            return coordinate;
        }
        if (group.equals("com.github.cccp-education.workspace-bom")) {
            return "education.cccp:" + artifact;
        }
        if (group.equals("com.github.cccp-education.conventions-gradle")) {
            return "education.cccp.build:" + artifact;
        }
        if (group.equals("com.github.cccp-education") && artifact.equals("video-kernel-gradle")) {
            return "education.cccp:video-kernel";
        }
        if (group.equals("com.github.cccp-education") && artifact.equals("asciidoc-kernel-gradle")) {
            return "education.cccp:asciidoc-kernel";
        }
        if (group.equals("com.github.cccp-education") && artifact.equals("api-key-pool-gradle")) {
            return "education.cccp:api-key-pool";
        }
        return "education.cccp:" + artifact;
    }
}
