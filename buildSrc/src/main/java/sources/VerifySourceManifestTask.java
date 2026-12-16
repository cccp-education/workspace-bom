package sources;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

/**
 * GBL-017 US-1 — fails when {@code sources.yml} is not a valid provenance manifest
 * or drifts from the version catalogue.
 *
 * The audit is static and deterministic (see {@link SourceManifestAudit}); the
 * catalogue is read from this repository only, never from a neighbour's working
 * tree (D5-RACE).
 */
public abstract class VerifySourceManifestTask extends DefaultTask {

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getManifest();

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getCatalogue();

    @TaskAction
    public void verify() {
        SourceManifest manifest = SourceManifest.parse(read(getManifest().get().getAsFile()));
        List<String> findings =
                SourceManifestAudit.auditManifest(
                        manifest,
                        SourceManifestAudit.internalAliasesFromCatalogue(
                                read(getCatalogue().get().getAsFile())));
        if (!findings.isEmpty()) {
            throw new GradleException(
                    "sources.yml is invalid or drifted from the catalogue (" + findings.size() + " finding(s)):\n"
                            + "  - " + String.join("\n  - ", findings)
                            + "\nThe manifest carries provenance only (group, name, layer, repo, subdir, mode);"
                            + " versions belong to gradle/libs.versions.toml. See GBL-017 D2.");
        }
        getLogger().lifecycle("SOURCES OK: " + manifest.entries().size() + " internal artefacts");
    }

    private static String read(File file) {
        try {
            return Files.readString(file.toPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }
}
