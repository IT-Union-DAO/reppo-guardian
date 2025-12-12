plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktor)
    alias(libs.plugins.ksp)

}

group = "su.dunkan.reppo"
version = "0.0.1"

application {
    mainClass = "io.ktor.server.netty.EngineMain"
}

dependencies {
    implementation(platform("com.google.devtools.ksp:com.google.devtools.ksp.gradle.plugin:2.3.3"))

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
    implementation(libs.jackson.datatype.jsr310)

    // Logging
    implementation(libs.kotlin.logging)

    // Koog AI Agent integration
    implementation(libs.koog.agents)
    implementation("ai.koog:prompt-executor-llms-all:0.5.3")

    // Database dependencies
    implementation("org.jetbrains.exposed:exposed-core:1.0.0-rc-3")
    implementation("org.jetbrains.exposed:exposed-dao:1.0.0-rc-3")
    implementation("org.jetbrains.exposed:exposed-jdbc:1.0.0-rc-3")
    implementation("org.jetbrains.exposed:exposed-java-time:1.0.0-rc-3")
    implementation("org.xerial:sqlite-jdbc:3.45.1.0")
    
    // Exposed migration dependencies
    implementation("org.jetbrains.exposed:exposed-migration-core:1.0.0-rc-3")
    implementation("org.jetbrains.exposed:exposed-migration-jdbc:1.0.0-rc-3")

    // Koin Dependency Injection
    implementation(libs.koin.core)
    implementation(libs.koin.ktor)
    implementation(libs.koin.logger.slf4j)
    implementation(libs.koin.core)
    implementation(libs.koin.annotations)
    ksp(libs.koin.ksp)


    testImplementation(libs.koin.test)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlin.test.junit)

}


ksp {
    arg("KOIN_CONFIG_CHECK", "true")
}
