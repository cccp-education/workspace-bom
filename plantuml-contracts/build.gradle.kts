import build.workspace.WorkspaceCatalogCoordinates

plugins {
    id("education.cccp.build.library")
    id("education.cccp.build.publishing")
    id("education.cccp.build.lint")
    // CNV-21-4 — frozen quality convention (explicit API, ABI, locking, warnings-as-errors).
    id("education.cccp.build.quality")
}

group = "education.cccp"
version = providers.gradleProperty("version").getOrElse("0.0.1")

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

    // Lock determinism: the JUnit BOM platform is explicit so resolution matches
    // between Maven Local (POM-only metadata) and Central (Gradle module metadata).
    testImplementation(platform("org.junit:junit-bom:5.12.2"))
}

publishingConventions {
    publicationType = "LIBRARY"
    createMavenPublication = true
    website = "https://github.com/cccp-education/workspace-bom"
    vcsUrl = "https://github.com/cccp-education/workspace-bom"
    developerEmail = "cccp.education@gmail.com"
    pomName = "PlantUML Contracts"
    pomDescription =
        "N0 shared library — cross-borough PlantUML diagram block contracts (PlantUmlBlock, PlantUmlStrategy, SyntaxValidationResult, PlantUmlSyntaxValidator, PlantUmlTranslationPort)"
    val relocationGroup = project.findProperty("relocationGroup")?.toString()
    if (relocationGroup != null) {
        relocationGroupId = relocationGroup
        relocationArtifactId = project.name
    }
}
