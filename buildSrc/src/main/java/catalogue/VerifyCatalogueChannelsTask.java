package catalogue;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;

/**
 * GBL-014-3 — checks catalogue drift and forbids coordinate mixing between the
 * JitPack and Central channels.
 *
 * The catalogues are {@code @Internal}: the task always runs and reports a
 * missing file with an actionable message (an {@code @InputFile} would fail
 * before the action with a less specific error).
 */
public abstract class VerifyCatalogueChannelsTask extends DefaultTask {
    @Internal
    public abstract RegularFileProperty getJitpackCatalogue();

    @Internal
    public abstract RegularFileProperty getCentralCatalogue();

    public VerifyCatalogueChannelsTask() {
        getOutputs().upToDateWhen(task -> false);
    }

    @TaskAction
    public void verify() {
        File jitpack = getJitpackCatalogue().get().getAsFile();
        File central = getCentralCatalogue().get().getAsFile();
        if (!central.isFile()) {
            throw new GradleException(
                    "Missing " + central + " — run ./gradlew generateCentralCatalogue");
        }
        try {
            List<String> findings =
                    CatalogueProjection.findings(
                            Files.readString(jitpack.toPath()),
                            Files.readString(central.toPath()));
            if (!findings.isEmpty()) {
                findings.forEach(finding -> getLogger().lifecycle("  - " + finding));
                throw new GradleException(findings.size() + " catalogue channel finding(s)");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the version catalogues", e);
        }
        getLogger().lifecycle("CATALOGUE OK: JitPack and Central projections are consistent and unmixed");
    }
}
