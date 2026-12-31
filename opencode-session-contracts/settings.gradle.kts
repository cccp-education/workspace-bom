@file:Suppress("UnstableApiUsage")

pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention").version("0.10.0")
    // CNV-20.6 / CNV-21-6 — channel, repositories, workspace catalogue `ws` and
    // JitPack shim are supplied by the shared settings plugin (data below).
    // CNV-25 — Central Portal publication is applied and configured by the
    // shared settings plugin (no local settings block).
    id("education.cccp.build.workspace").version("0.0.62")
}

workspaceConventions {
    catalogVersion = "0.0.281"
    jitpackCatalogVersion = "0.0.136"
    jitpackConventionsVersion = "0.0.19"
    projectName = "opencode-session-contracts"
    useMavenLocal = true
}

rootProject.name = "opencode-session-contracts"
