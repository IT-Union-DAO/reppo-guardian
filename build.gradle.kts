plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktor)
    kotlin("plugin.serialization") version "2.2.0"
}

group = "su.dunkan"
version = "0.0.1"

application {
    mainClass = "io.ktor.server.netty.EngineMain"
}

dependencies {
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.serialization.jackson)
    implementation(libs.ktor.server.netty)
    implementation(libs.logback.classic)
    implementation(libs.ktor.server.config.yaml)
    
    // Discord bot dependencies
    implementation(libs.kord.core)
    
    // HTTP client for LLM API
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.client.logging)
    
    // JSON processing
    implementation(libs.jackson.databind)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    
    // Logging
    implementation(libs.kotlin.logging)
    
    // Koog AI Agent integration
    implementation(libs.koog.agents)
    implementation("ai.koog:prompt-executor-llms-all:0.5.3")
    
    // Database dependencies
    implementation("org.xerial:sqlite-jdbc:3.45.1.0")
    implementation("com.zaxxer:HikariCP:5.0.1")
    
    // Koin dependency injection
    implementation("io.insert-koin:koin-core:3.5.3")
    implementation("io.insert-koin:koin-ktor:3.5.3")
    implementation("io.insert-koin:koin-logger-slf4j:3.5.3")
    
    // Database migration
    implementation("org.flywaydb:flyway-core:9.22.3")
    
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlin.test.junit)
    testImplementation("io.insert-koin:koin-test:3.5.3")
    testImplementation("org.xerial:sqlite-jdbc:3.45.1.0")
}
