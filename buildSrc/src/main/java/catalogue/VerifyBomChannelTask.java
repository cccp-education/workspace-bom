package catalogue;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;

/** GBL-014-3b — the generated BOM POM must only contain the selected channel's coordinates. */
public abstract class VerifyBomChannelTask extends DefaultTask {
    @Internal
    public abstract RegularFileProperty getPom();

    @Input
    public abstract Property<String> getChannel();

    public VerifyBomChannelTask() {
        getOutputs().upToDateWhen(task -> false);
    }

    @TaskAction
    public void verify() {
        String channel = getChannel().get();
        String forbidden = channel.equals("central") ? "com.github.cccp-education" : "education.cccp";
        File pom = getPom().get().getAsFile();
        String text;
        try {
            text = Files.readString(pom.toPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + pom, e);
        }
        int start = text.indexOf("<dependencyManagement>");
        int end = text.indexOf("</dependencyManagement>");
        String dependencies =
                (start >= 0 && end > start)
                        ? text.substring(start + "<dependencyManagement>".length(), end)
                        : "";
        if (dependencies.contains(forbidden)) {
            throw new GradleException(
                    "BOM channel=" + channel + " contains a forbidden '" + forbidden + "' coordinate "
                            + "in <dependencyManagement>");
        }
        getLogger().lifecycle("BOM OK: channel=" + channel + ", no '" + forbidden + "' coordinate");
    }
}
