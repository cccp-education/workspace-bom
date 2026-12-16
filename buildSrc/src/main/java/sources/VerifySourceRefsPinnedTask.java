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
 * GBL-017 US-1 — fails when {@code sources.lock.yml} references an unknown alias
 * or a ref that is not pinned (a 40-hex SHA or a {@code vX.Y.Z} tag).
 *
 * A branch ref would make the integration build depend on when it ran, and race
 * with the parallel sessions; it is refused here, at build time.
 */
public abstract class VerifySourceRefsPinnedTask extends DefaultTask {

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getLock();

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getManifest();

    @TaskAction
    public void verify() {
        SourceLock lock = SourceLock.parse(read(getLock().get().getAsFile()));
        SourceManifest manifest = SourceManifest.parse(read(getManifest().get().getAsFile()));
        List<String> findings = SourceManifestAudit.auditLock(lock, manifest);
        if (!findings.isEmpty()) {
            throw new GradleException(
                    "sources.lock.yml is invalid (" + findings.size() + " finding(s)):\n"
                            + "  - " + String.join("\n  - ", findings)
                            + "\nOnly a 40-hex commit SHA or a vX.Y.Z tag is accepted (GBL-017 D3).");
        }
        getLogger().lifecycle("SOURCES LOCK OK: " + lock.refs().size() + " pinned source(s)");
    }

    private static String read(File file) {
        try {
            return Files.readString(file.toPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }
}
