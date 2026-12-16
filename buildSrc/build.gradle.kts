plugins {
    `java-library`
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.14.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.14.3")
}

tasks.test {
    useJUnitPlatform()
}

// Gradle builds buildSrc with `jar` only, so its tests would never run. Make the
// jar depend on them: the pure `sources.*` audit is then proven on every build
// (and in CI), not just when someone remembers to invoke it (GBL-017 US-1).
tasks.named("jar") {
    dependsOn(tasks.named("test"))
}
