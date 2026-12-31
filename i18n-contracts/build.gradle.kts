import build.workspace.WorkspaceCatalogCoordinates
import java.time.Duration

plugins {
    id("education.cccp.build.library")
    id("education.cccp.build.publishing")
    id("education.cccp.build.lint")
    // CNV-21-4 — frozen quality convention (explicit API, ABI, locking, warnings-as-errors).
    id("education.cccp.build.quality")
}

group = "education.cccp"
version = providers.gradleProperty("version").getOrElse("0.0.5")

// PINS-BOM-5 — channel-aware workspace-bom platform derived from the `ws` catalogue.
val workspaceBomPlatform: String =
    WorkspaceCatalogCoordinates.workspaceBomNotation(
        providers.gradleProperty("channel").getOrElse("central"),
        ws.versions.workspace.bom
            .get(),
    )

dependencies {
    testImplementation(platform(workspaceBomPlatform))
    testRuntimeOnly(platform(workspaceBomPlatform))

    implementation(kotlin("stdlib"))

    // MEM-3.5 — the N0 BDD suite (`i18n_contracts.feature`) mirrors the sibling
    // contract modules (runtime-contracts): Cucumber on the JUnit Platform.
    testImplementation(libs.bundles.cucumber)
}

// MEM-3.5 — Cucumber BDD runner for the i18n contracts.
// Local = Build, Tests = CI: the cross-borough CI runs `check` in this
// standalone N0 build (`n0-contracts` matrix in workspace-bom), and `check`
// depends on this task so the feature is never a "test fantôme" (S-269).
val cucumberTest =
    tasks.register<Test>("cucumberTest") {
        description = "Runs Cucumber BDD tests (i18n-contracts)"
        group = "verification"
        testClassesDirs =
            sourceSets.test
                .get()
                .output.classesDirs
        classpath = configurations.testRuntimeClasspath.get() +
            sourceSets.test.get().output +
            sourceSets.main.get().output +
            files(tasks.jar.get().archiveFile)

        dependsOn(tasks.classes)
        useJUnitPlatform { excludeEngines("junit-jupiter") }
        systemProperty("cucumber.junit-platform.naming-strategy", "long")
        maxHeapSize = "1g"
        maxParallelForks = 1
        forkEvery = 1
        jvmArgs("-XX:+UseSerialGC", "-XX:MaxMetaspaceSize=256m", "-XX:TieredStopAtLevel=1")
        timeout.set(Duration.ofMinutes(5))

        outputs.upToDateWhen { false }
    }

tasks.named("check") {
    dependsOn(cucumberTest)
}

publishingConventions {
    publicationType = "LIBRARY"
    createMavenPublication = true
    website = "https://github.com/cccp-education/workspace-bom"
    vcsUrl = "https://github.com/cccp-education/workspace-bom"
    developerEmail = "cccp.education@gmail.com"
    pomName = "i18n Contracts"
    pomDescription =
        "N0 shared library — cross-borough internationalization contracts (SupportedLanguage, LanguageCatalog, I18nConfig, MessageBundle, LocaleResolver, TranslationService)"
    val relocationGroup = project.findProperty("relocationGroup")?.toString()
    if (relocationGroup != null) {
        relocationGroupId = relocationGroup
        relocationArtifactId = project.name
    }
}
