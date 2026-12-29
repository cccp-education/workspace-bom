plugins {
    id("education.cccp.build.library")
    id("education.cccp.build.publishing")
    id("education.cccp.build.lint")
    // CNV-21-4 — frozen quality convention (explicit API, ABI, locking, warnings-as-errors).
    id("education.cccp.build.quality")
}

group = "education.cccp"
version = providers.gradleProperty("version").getOrElse("0.0.1")

dependencies {
    implementation(kotlin("stdlib"))
}

publishingConventions {
    publicationType = "LIBRARY"
    createMavenPublication = true
    website = "https://github.com/cccp-education/workspace-bom"
    vcsUrl = "https://github.com/cccp-education/workspace-bom"
    developerEmail = "cccp.education@gmail.com"
    pomName = "OCR Contracts"
    pomDescription = "N0 shared library — cross-borough OCR port contracts (OcrEngine, OcrRequest, OcrResult)"
    val relocationGroup = project.findProperty("relocationGroup")?.toString()
    if (relocationGroup != null) {
        relocationGroupId = relocationGroup
        relocationArtifactId = project.name
    }
}
