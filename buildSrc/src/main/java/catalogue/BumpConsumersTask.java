package catalogue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;

/**
 * EPIC BOM-PROPAGATION — the **actuator** of the propagation loop.
 *
 * Rewrites the single cross-borough pin (`workspaceCatalogVersion=<version>` in
 * a consumer's `gradle.properties`) across the sibling consumer repositories.
 * Since every migrated consumer derives its BOM platform and its artefact
 * version from that catalogue, bumping this one line is the whole propagation.
 *
 * Safety contract:
 * <ul>
 *   <li>**Dry-run by default** — nothing is written unless
 *       {@code -PbumpConsumers.apply=true} is passed.</li>
 *   <li>It never runs git and never compiles: committing the change (and letting
 *       CI compile) stays an explicit, reviewable step.</li>
 *   <li>Only consumers that already carry the pin are touched: a build still
 *       using a literal {@code workspace-catalog:X} line is reported as not
 *       migrated, not silently rewritten.</li>
 * </ul>
 */
public abstract class BumpConsumersTask extends DefaultTask {

    private static final String PIN_KEY = "workspaceCatalogVersion";

    private static final Pattern PIN_LINE =
            Pattern.compile("^(\\s*" + PIN_KEY + "\\s*=\\s*)(\\S+)(\\s*)$");

    private static final Pattern ANY_CATALOG_PIN =
            Pattern.compile("workspace-(?:catalog|bom)\\s*[:=]");

    /** The target catalogue/BOM version (the freshly published one). */
    @Input
    public abstract Property<String> getWorkspaceVersion();

    /** Root scanned for consumer builds (default: the sibling `foundry/public`). */
    @Internal
    public abstract DirectoryProperty getConsumersRoot();

    @Input
    public abstract Property<Boolean> getApplyChanges();

    public BumpConsumersTask() {
        getOutputs().upToDateWhen(task -> false);
    }

    @TaskAction
    public void bump() throws IOException {
        String version = getWorkspaceVersion().get().trim();
        Path root = getConsumersRoot().get().getAsFile().toPath();
        boolean apply = Boolean.TRUE.equals(getApplyChanges().get());
        if (!Files.isDirectory(root)) {
            throw new GradleException("bumpConsumers: consumersRoot does not exist: " + root);
        }

        List<Path> propertyFiles = new ArrayList<>();
        List<Path> notMigrated = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            walk.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().equals("gradle.properties"))
                    .filter(path -> allowed(path, root))
                    .forEach(propertyFiles::add);
        }

        int scanned = 0;
        int changed = 0;
        int already = 0;

        for (Path file : propertyFiles) {
            List<String> lines = Files.readAllLines(file);
            boolean hasPin = lines.stream().anyMatch(line -> PIN_LINE.matcher(line).matches());
            if (!hasPin) {
                if (lines.stream().anyMatch(line -> ANY_CATALOG_PIN.matcher(line).find())) {
                    notMigrated.add(file);
                }
                continue;
            }
            scanned++;

            List<String> rewritten = new ArrayList<>(lines.size());
            boolean changedFile = false;
            for (String line : lines) {
                Matcher matcher = PIN_LINE.matcher(line);
                if (matcher.matches() && !matcher.group(2).equals(version)) {
                    line = matcher.group(1) + version + matcher.group(3);
                    changedFile = true;
                }
                rewritten.add(line);
            }

            if (changedFile) {
                changed++;
                getLogger().lifecycle((apply ? "BUMP " : "WOULD BUMP ") + relativize(file, root) + " -> " + version);
                if (apply) {
                    Files.write(file, rewritten);
                }
            } else {
                already++;
            }
        }

        notMigrated.forEach(
                file ->
                        getLogger()
                                .lifecycle(
                                        "SKIP (not migrated, literal pin) "
                                                + relativize(file, root)
                                                + " — apply EPIC BOM-PROPAGATION US-1 first"));

        String mode = apply ? "" : " (dry-run; pass -PbumpConsumers.apply=true to write)";
        getLogger()
                .lifecycle(
                        "BOM-PROPAGATION: "
                                + scanned
                                + " migrated pin(s), "
                                + changed
                                + (apply ? " bumped, " : " to bump, ")
                                + already
                                + " already at "
                                + version
                                + ", "
                                + notMigrated.size()
                                + " not migrated"
                                + mode);
    }

    private static boolean allowed(Path path, Path root) {
        Path relative = root.relativize(path);
        for (Path part : relative) {
            String name = part.toString();
            if (name.equals("build")
                    || name.equals(".gradle")
                    || name.equals(".git")
                    || name.equals("node_modules")
                    || name.equals("out")) {
                return false;
            }
        }
        return true;
    }

    private static String relativize(Path file, Path root) {
        return root.relativize(file).toString();
    }
}
