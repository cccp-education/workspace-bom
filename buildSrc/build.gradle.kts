/**
 * GBL-017 US-2 — build logic local to the workspace authority.
 *
 * `kotlin-dsl` is applied so the umbrella generator is Kotlin, unit-tested and
 * configuration-cache safe (same pattern as `jhipster-gradle-plugins/buildSrc`).
 *
 * Why not `conventions` (where GBL-018/D13 puts shared logic): a session never
 * publishes (GBL-017 D12), so new build logic cannot be consumed through a fresh
 * Central release. The generator is also workspace-specific — one umbrella
 * exists. When CNV-20 V2 lands the `education.cccp.build.workspace` settings
 * plugin, this logic moves there and buildSrc keeps only the data (paths).
 */
plugins {
    `kotlin-dsl`
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.14.3")
}

tasks.test {
    useJUnitPlatform()
}
