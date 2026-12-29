plugins {
    id("education.cccp.build.library")
    id("education.cccp.build.publishing")
    id("education.cccp.build.lint")
    // CNV-21-4 — frozen quality convention (explicit API, ABI, locking, warnings-as-errors).
    id("education.cccp.build.quality")
}

group = "education.cccp"
version = providers.gradleProperty("version").getOrElse("0.0.2")

dependencies {
    // Zéro dépendance sauf kotlin-stdlib — contrat pur N0
    implementation(kotlin("stdlib"))
}

publishingConventions {
    publicationType = "LIBRARY"
    createMavenPublication = true
    website = "https://github.com/cccp-education/workspace-bom"
    vcsUrl = "https://github.com/cccp-education/workspace-bom"
    developerEmail = "cccp.edu@gmail.com"
    pomName = "LLM Pool Contracts"
    pomDescription = "N0 shared library — cross-borough LLM instance pool contracts (InstancePool, RotationStrategy, QuotaState)"
    val relocationGroup = project.findProperty("relocationGroup")?.toString()
    if (relocationGroup != null) {
        relocationGroupId = relocationGroup
        relocationArtifactId = project.name
    }
}
