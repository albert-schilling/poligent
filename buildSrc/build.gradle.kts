plugins {
    `kotlin-dsl`
    id("org.jlleitschuh.gradle.ktlint") version "15.0.0"
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

ktlint {
    // The same version as in apps/api/build.gradle.kts.
    version = "2.0.0"
}

tasks.test {
    useJUnitPlatform()
}
