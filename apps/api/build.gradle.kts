plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.spring") version "2.4.21"
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.jlleitschuh.gradle.ktlint") version "15.0.0"
}

group = "de.poligent"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.modulith:spring-modulith-bom:2.2.0")
        mavenBom("org.springframework.ai:spring-ai-bom:2.1.0")
    }
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-restclient")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springframework.ai:spring-ai-starter-model-ollama")
    implementation("org.springframework.modulith:spring-modulith-starter-core")
    implementation("tools.jackson.module:jackson-module-kotlin")
    runtimeOnly("org.postgresql:postgresql")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testImplementation("org.springframework.modulith:spring-modulith-starter-test")
    testImplementation("com.tngtech.archunit:archunit:1.5.1")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("tools.jackson.dataformat:jackson-dataformat-yaml")
    testImplementation("org.wiremock.integrations:wiremock-spring-boot:4.4.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    compilerOptions {
        // Treats Spring's nullability annotations as Kotlin types.
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

ktlint {
    // The plugin's default ktlint (1.5) can't parse files when Kotlin 2.4 is on the classpath.
    version = "2.0.0"
}

tasks.test {
    // The eval needs Ollama and DIP and takes minutes, so CI and the pre-commit hook skip it.
    useJUnitPlatform { excludeTags("eval") }
}

// Scores search with a real embedding model against eval/relevance/cases.yaml. See eval/README.md.
tasks.register<Test>("evalRetrieval") {
    description = "Runs the retrieval eval with the model given by -Pmodel."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("eval") }
    // Empty without -Pmodel: the eval then lists the models. Failing here would fail every build.
    systemProperty("eval.model", providers.gradleProperty("model").getOrElse(""))
    systemProperty("eval.cases", rootDir.resolve("eval/relevance/cases.yaml").path)
    systemProperty("eval.reports", layout.buildDirectory.dir("reports/eval").get().asFile.path)
    // Its inputs are outside Gradle's view (models, DIP), so it always runs.
    outputs.upToDateWhen { false }
    // Prints the report.
    testLogging.showStandardStreams = true
}
