plugins {
    // Downloads the JDK the toolchain asks for when it is not installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "poligent"

// Named "api", not ":apps:api", so Nx and Gradle use the same short name.
include("api")
project(":api").projectDir = file("apps/api")
