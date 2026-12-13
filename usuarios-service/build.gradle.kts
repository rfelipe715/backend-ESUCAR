import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.spring")
    id("org.springframework.boot")
}

group = "cl.esucar"
version = "1.0.0"
description = "Microservicio de usuarios, autenticación y roles de ESUCAR"

kotlin {
    jvmToolchain(17)
    compilerOptions { freeCompilerArgs.add("-Xjsr305=strict") }
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    // Solo el módulo de cifrado (BCrypt), no el filtro completo de Spring Security.
    implementation("org.springframework.security:spring-security-crypto")
    implementation("com.auth0:java-jwt:4.6.2")
    runtimeOnly("org.xerial:sqlite-jdbc")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test { useJUnitPlatform() }

// Solo se genera el jar ejecutable (bootJar).
tasks.jar { enabled = false }
