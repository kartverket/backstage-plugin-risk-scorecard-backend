plugins {
    val kotlinPluginsVersion = "2.5.0"
    kotlin("jvm") version kotlinPluginsVersion
    kotlin("plugin.spring") version kotlinPluginsVersion
    kotlin("plugin.serialization") version kotlinPluginsVersion
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.jlleitschuh.gradle.ktlint") version "15.0.1"
}

ktlint {
    version.set("1.6.0")
}

// io.spring.dependency-management forces Spring Boot's managed Kotlin version (= the Kotlin plugin version) onto
// every configuration, including ktlint's. ktlint must run with the Kotlin compiler version it was built against.
configurations.matching { it.name.startsWith("ktlint") }.configureEach {
    resolutionStrategy.eachDependency {
        val requestedVersion = requested.version
        if (requested.group == "org.jetbrains.kotlin" && !requestedVersion.isNullOrEmpty()) {
            useVersion(requestedVersion)
        }
    }
}

group = "no"
version = "0.0.1-SNAPSHOT"

kotlin {
    jvmToolchain(25)
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

extra["logback.version"] = "1.5.35"
extra["tomcat.version"] = "11.0.26"

repositories {
    mavenCentral()
}

val jsonSchemaValidatorVersion = "3.0.9"
val nimbusdsVersion = "10.11.1"
val bouncyCastleVersion = "1.87"
val mockkVersion = "1.14.13"
val junitVersion = "6.1.3"
val springdocVersion = "3.2.1"

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-webflux")

    implementation("org.springframework.security:spring-security-oauth2-jose")
    implementation("org.springframework.security:spring-security-oauth2-resource-server")
    implementation("com.nimbusds:nimbus-jose-jwt:$nimbusdsVersion") {
        because("spring-security-oauth2-jose requires an external library for JWT encoding, like Nimbus-JOSE-JWT.")
    }
    runtimeOnly("org.bouncycastle:bcpkix-jdk18on:$bouncyCastleVersion") {
        because("Used by nimbus-jose-jwt for parsing of PEM certificates in dev/prod environments.")
    }

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactor")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json")

    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml")

    implementation("io.micrometer:micrometer-registry-prometheus") {
        because("Provides endpoints for health and event monitoring that are used in SKIP and Docker.")
    }

    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:$springdocVersion") {
        because("Auto-generates OpenAPI 3.0 specification and provides Swagger UI for API documentation.")
    }

    implementation("com.networknt:json-schema-validator:$jsonSchemaValidatorVersion")

    testImplementation(platform("org.junit:junit-bom:$junitVersion")) {
        because("The BOM (bill of materials) provides correct versions for all JUnit libraries used.")
    }
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("net.bytebuddy:byte-buddy")
    testImplementation("net.bytebuddy:byte-buddy-agent")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test")
    testImplementation("io.mockk:mockk:$mockkVersion")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.named<org.springframework.boot.gradle.tasks.run.BootRun>("bootRun") {
    jvmArgs(
        "--add-opens",
        "java.base/java.nio=ALL-UNNAMED",
        "-Dio.netty.tryReflectionSetAccessible=true",
    )
}

tasks.named("build") {
    if (rootProject.file(".git").exists()) {
        dependsOn("addKtlintCheckGitPreCommitHook")
    }
}
