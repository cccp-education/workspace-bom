package catalogue;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;

/** GBL-014-3 — writes the Central projection of the JitPack version catalogue. */
public abstract class GenerateCentralCatalogueTask extends DefaultTask {
    @InputFile
    public abstract RegularFileProperty getJitpackCatalogue();

    @OutputFile
    public abstract RegularFileProperty getCentralCatalogue();

    @TaskAction
    public void generate() {
        File source = getJitpackCatalogue().get().getAsFile();
        File target = getCentralCatalogue().get().getAsFile();
        try {
            File parent = target.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            Files.writeString(target.toPath(), CatalogueProjection.project(Files.readString(source.toPath())));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot project " + source + " into " + target, e);
        }
        getLogger().lifecycle("CATALOGUE GENERATED: " + target.getName());
    }
}
