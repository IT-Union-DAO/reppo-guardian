package su.dunkan.config

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.runBlocking
import su.dunkan.database.DatabaseInitializer
import su.dunkan.database.ConfigurationRepository
import su.dunkan.di.DatabaseModule
import su.dunkan.di.ConfigurationModule
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.test.KoinTest
import org.koin.test.inject

/**
 * Integration tests for the configuration system.
 * Tests the complete configuration workflow with database.
 */
class ConfigurationIntegrationTest : DescribeSpec(), KoinTest {
    
    private val databaseInitializer: DatabaseInitializer by inject()
    private val configurationRepository: ConfigurationRepository by inject()
    
    override fun beforeTest() {
        startKoin {
            modules(
                DatabaseModule,
                ConfigurationModule
            )
        }
        
        // Initialize test database
        val testConfig = TestConfiguration.createTestApplicationConfiguration()
        databaseInitializer.initialize()
    }
    
    override fun afterTest() {
        stopKoin()
    }
    
    describe("Complete configuration workflow") {
        
        it("should save and retrieve complete application configuration") {
            runBlocking {
                // Given
                val appConfig = TestConfiguration.createProductionLikeTestConfiguration()
                
                // When
                configurationRepository.saveDiscordConfiguration(appConfig.discordConfiguration)
                configurationRepository.saveLLMConfiguration(appConfig.llmConfiguration)
                configurationRepository.saveLoggingConfiguration(appConfig.loggingConfiguration)
                
                // Then
                val retrievedDiscord = configurationRepository.getDiscordConfiguration()
                val retrievedLLM = configurationRepository.getLLMConfiguration()
                val retrievedLogging = configurationRepository.getLoggingConfiguration()
                
                retrievedDiscord shouldNotBe null
                retrievedLLM shouldNotBe null
                retrievedLogging shouldNotBe null
                
                retrievedDiscord!!.botToken shouldBe appConfig.discordConfiguration.botToken
                retrievedLLM!!.provider shouldBe appConfig.llmConfiguration.provider
                retrievedLogging!!.datasetPath shouldBe appConfig.loggingConfiguration.datasetPath
            }
        }
        
        it("should validate complete application configuration") {
            runBlocking {
                // Given
                val validConfig = TestConfiguration.createTestApplicationConfiguration()
                
                // When
                configurationRepository.saveDiscordConfiguration(validConfig.discordConfiguration)
                configurationRepository.saveLLMConfiguration(validConfig.llmConfiguration)
                configurationRepository.saveLoggingConfiguration(validConfig.loggingConfiguration)
                
                val summary = validConfig.getConfigurationSummary()
                
                // Then
                summary.isProductionReady shouldBe true
                summary.discordReady shouldBe true
                summary.llmReady shouldBe true
                summary.loggingReady shouldBe true
                summary.databaseReady shouldBe true
            }
        }
        
        it("should detect invalid configuration") {
            runBlocking {
                // Given
                val invalidConfig = TestConfiguration.createInvalidConfiguration()
                
                // When
                val summary = invalidConfig.getConfigurationSummary()
                
                // Then
                summary.isProductionReady shouldBe false
                // At least one component should not be ready
                !(summary.discordReady && summary.llmReady && summary.loggingReady && summary.databaseReady) shouldBe true
            }
        }
    }
    
    describe("Configuration migration workflow") {
        
        it("should migrate from environment-based to database-based configuration") {
            runBlocking {
                // Given
                val envBasedConfig = TestConfiguration.createFromEnvironmentWithFallback()
                
                // When
                configurationRepository.saveDiscordConfiguration(envBasedConfig.discordConfiguration)
                configurationRepository.saveLLMConfiguration(envBasedConfig.llmConfiguration)
                configurationRepository.saveLoggingConfiguration(envBasedConfig.loggingConfiguration)
                
                // Then
                val dbBasedConfig = ApplicationConfiguration(
                    discordConfiguration = configurationRepository.getDiscordConfiguration()!!,
                    llmConfiguration = configurationRepository.getLLMConfiguration()!!,
                    loggingConfiguration = configurationRepository.getLoggingConfiguration()!!,
                    databaseConfiguration = configurationRepository.getDatabaseConfiguration()!!
                )
                
                dbBasedConfig.discordConfiguration.botToken shouldBe envBasedConfig.discordConfiguration.botToken
                dbBasedConfig.llmConfiguration.provider shouldBe envBasedConfig.llmConfiguration.provider
                dbBasedConfig.loggingConfiguration.datasetPath shouldBe envBasedConfig.loggingConfiguration.datasetPath
            }
        }
    }
    
    describe("Configuration hot-reload simulation") {
        
        it("should handle configuration updates gracefully") {
            runBlocking {
                // Given
                val originalConfig = TestConfiguration.createTestApplicationConfiguration()
                configurationRepository.saveDiscordConfiguration(originalConfig.discordConfiguration)
                configurationRepository.saveLLMConfiguration(originalConfig.llmConfiguration)
                configurationRepository.saveLoggingConfiguration(originalConfig.loggingConfiguration)
                
                // When - simulate configuration update
                val updatedConfig = originalConfig.copy(
                    discordConfiguration = originalConfig.discordConfiguration.copy(
                        useKoogClassifier = !originalConfig.discordConfiguration.useKoogClassifier
                    )
                )
                
                configurationRepository.saveDiscordConfiguration(updatedConfig.discordConfiguration)
                
                // Then
                val retrievedConfig = configurationRepository.getDiscordConfiguration()
                retrievedConfig shouldNotBe null
                retrievedConfig!!.useKoogClassifier shouldBe updatedConfig.discordConfiguration.useKoogClassifier
                
                // Other configurations should remain unchanged
                val retrievedLLM = configurationRepository.getLLMConfiguration()
                retrievedLLM shouldNotBe null
                retrievedLLM!!.provider shouldBe originalConfig.llmConfiguration.provider
            }
        }
    }
    
    describe("Database health and recovery") {
        
        it("should maintain database health during operations") {
            runBlocking {
                // Given
                val config = TestConfiguration.createTestApplicationConfiguration()
                
                // When - perform multiple operations
                repeat(10) {
                    configurationRepository.saveDiscordConfiguration(config.discordConfiguration)
                    configurationRepository.saveLLMConfiguration(config.llmConfiguration)
                    configurationRepository.saveLoggingConfiguration(config.loggingConfiguration)
                    
                    val health = configurationRepository.healthCheck()
                    health.isHealthy shouldBe true
                }
                
                // Then - database should remain healthy
                val finalHealth = configurationRepository.healthCheck()
                finalHealth.isHealthy shouldBe true
            }
        }
    }
    
    describe("Concurrent configuration access") {
        
        it("should handle concurrent configuration updates") {
            runBlocking {
                // Given
                val config = TestConfiguration.createTestApplicationConfiguration()
                configurationRepository.saveDiscordConfiguration(config.discordConfiguration)
                
                // When - perform concurrent updates
                val jobs = (1..5).map { i ->
                    kotlinx.coroutines.async {
                        val updatedConfig = config.discordConfiguration.copy(
                            maxMessageLength = 2000 + i
                        )
                        configurationRepository.saveDiscordConfiguration(updatedConfig)
                    }
                }
                
                // Wait for all operations to complete
                jobs.forEach { it.await() }
                
                // Then - final state should be consistent
                val finalConfig = configurationRepository.getDiscordConfiguration()
                finalConfig shouldNotBe null
                finalConfig!!.maxMessageLength shouldBe config.discordConfiguration.maxMessageLength + 5 // Last update
            }
        }
    }
})