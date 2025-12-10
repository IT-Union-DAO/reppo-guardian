package su.dunkan.database

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.runBlocking
import su.dunkan.config.TestConfiguration
import su.dunkan.config.DiscordConfiguration
import su.dunkan.config.LLMConfiguration
import su.dunkan.config.LoggingConfiguration
import su.dunkan.config.DatabaseConfiguration

/**
 * Unit tests for ConfigurationRepository.
 * Tests CRUD operations, validation, and error handling.
 */
class ConfigurationRepositoryTest : DescribeSpec({
    
    lateinit var repository: ConfigurationRepository
    lateinit var databaseInitializer: DatabaseInitializer
    
    beforeTest {
        // Initialize in-memory database for testing
        val testConfig = TestConfiguration.createTestApplicationConfiguration()
        databaseInitializer = DatabaseInitializer(testConfig.databaseConfiguration)
        databaseInitializer.initialize()
        
        repository = databaseInitializer.getConfigurationRepository()
    }
    
    afterTest {
        // Clean up database after each test
        databaseInitializer.close()
    }
    
    describe("Discord configuration operations") {
        
        it("should save and retrieve Discord configuration") {
            runBlocking {
                // Given
                val discordConfig = TestConfiguration.createTestDiscordConfiguration()
                
                // When
                repository.saveDiscordConfiguration(discordConfig)
                val retrievedConfig = repository.getDiscordConfiguration()
                
                // Then
                retrievedConfig shouldNotBe null
                retrievedConfig!!.botToken shouldBe discordConfig.botToken
                retrievedConfig.shadowCopyChannelId shouldBe discordConfig.shadowCopyChannelId
                retrievedConfig.useKoogClassifier shouldBe discordConfig.useKoogClassifier
            }
        }
        
        it("should update Discord configuration") {
            runBlocking {
                // Given
                val originalConfig = TestConfiguration.createTestDiscordConfiguration()
                repository.saveDiscordConfiguration(originalConfig)
                
                val updatedConfig = originalConfig.copy(
                    useKoogClassifier = !originalConfig.useKoogClassifier,
                    maxMessageLength = 3000
                )
                
                // When
                repository.saveDiscordConfiguration(updatedConfig)
                val retrievedConfig = repository.getDiscordConfiguration()
                
                // Then
                retrievedConfig shouldNotBe null
                retrievedConfig!!.useKoogClassifier shouldBe updatedConfig.useKoogClassifier
                retrievedConfig.maxMessageLength shouldBe updatedConfig.maxMessageLength
            }
        }
        
        it("should delete Discord configuration") {
            runBlocking {
                // Given
                val discordConfig = TestConfiguration.createTestDiscordConfiguration()
                repository.saveDiscordConfiguration(discordConfig)
                
                // When
                repository.deleteDiscordConfiguration()
                val retrievedConfig = repository.getDiscordConfiguration()
                
                // Then
                retrievedConfig shouldBe null
            }
        }
    }
    
    describe("LLM configuration operations") {
        
        it("should save and retrieve LLM configuration") {
            runBlocking {
                // Given
                val llmConfig = TestConfiguration.createTestLLMConfiguration()
                
                // When
                repository.saveLLMConfiguration(llmConfig)
                val retrievedConfig = repository.getLLMConfiguration()
                
                // Then
                retrievedConfig shouldNotBe null
                retrievedConfig!!.provider shouldBe llmConfig.provider
                retrievedConfig.model shouldBe llmConfig.model
                retrievedConfig.apiKey shouldBe llmConfig.apiKey
                retrievedConfig.temperature shouldBe llmConfig.temperature
            }
        }
        
        it("should update LLM configuration") {
            runBlocking {
                // Given
                val originalConfig = TestConfiguration.createTestLLMConfiguration()
                repository.saveLLMConfiguration(originalConfig)
                
                val updatedConfig = originalConfig.copy(
                    temperature = 0.9,
                    maxTokens = 2000
                )
                
                // When
                repository.saveLLMConfiguration(updatedConfig)
                val retrievedConfig = repository.getLLMConfiguration()
                
                // Then
                retrievedConfig shouldNotBe null
                retrievedConfig!!.temperature shouldBe updatedConfig.temperature
                retrievedConfig.maxTokens shouldBe updatedConfig.maxTokens
            }
        }
        
        it("should delete LLM configuration") {
            runBlocking {
                // Given
                val llmConfig = TestConfiguration.createTestLLMConfiguration()
                repository.saveLLMConfiguration(llmConfig)
                
                // When
                repository.deleteLLMConfiguration()
                val retrievedConfig = repository.getLLMConfiguration()
                
                // Then
                retrievedConfig shouldBe null
            }
        }
    }
    
    describe("Logging configuration operations") {
        
        it("should save and retrieve logging configuration") {
            runBlocking {
                // Given
                val loggingConfig = TestConfiguration.createTestLoggingConfiguration()
                
                // When
                repository.saveLoggingConfiguration(loggingConfig)
                val retrievedConfig = repository.getLoggingConfiguration()
                
                // Then
                retrievedConfig shouldNotBe null
                retrievedConfig!!.datasetPath shouldBe loggingConfig.datasetPath
                retrievedConfig.logLevel shouldBe loggingConfig.logLevel
                retrievedConfig.enableJsonLogging shouldBe loggingConfig.enableJsonLogging
            }
        }
        
        it("should update logging configuration") {
            runBlocking {
                // Given
                val originalConfig = TestConfiguration.createTestLoggingConfiguration()
                repository.saveLoggingConfiguration(originalConfig)
                
                val updatedConfig = originalConfig.copy(
                    logLevel = "WARN",
                    maxFileSizeMb = 50
                )
                
                // When
                repository.saveLoggingConfiguration(updatedConfig)
                val retrievedConfig = repository.getLoggingConfiguration()
                
                // Then
                retrievedConfig shouldNotBe null
                retrievedConfig!!.logLevel shouldBe updatedConfig.logLevel
                retrievedConfig.maxFileSizeMb shouldBe updatedConfig.maxFileSizeMb
            }
        }
        
        it("should delete logging configuration") {
            runBlocking {
                // Given
                val loggingConfig = TestConfiguration.createTestLoggingConfiguration()
                repository.saveLoggingConfiguration(loggingConfig)
                
                // When
                repository.deleteLoggingConfiguration()
                val retrievedConfig = repository.getLoggingConfiguration()
                
                // Then
                retrievedConfig shouldBe null
            }
        }
    }
    
    describe("Moderator public key operations") {
        
        it("should save and retrieve moderator public key") {
            runBlocking {
                // Given
                val discordId = "123456789012345678"
                val publicKey = "0x1234567890abcdef1234567890abcdef1234567890"
                
                // When
                repository.saveModeratorPublicKey(discordId, publicKey)
                val retrievedKey = repository.getModeratorPublicKey(discordId)
                
                // Then
                retrievedKey shouldBe publicKey
            }
        }
        
        it("should retrieve all moderator public keys") {
            runBlocking {
                // Given
                val keys = mapOf(
                    "123456789012345678" to "0x1111111111111111111111111111111111111111111",
                    "234567890123456789" to "0x2222222222222222222222222222222222222222222",
                    "345678901234567890" to "0x3333333333333333333333333333333333333333333"
                )
                
                // When
                keys.forEach { (discordId, publicKey) ->
                    repository.saveModeratorPublicKey(discordId, publicKey)
                }
                val retrievedKeys = repository.getAllModeratorPublicKeys()
                
                // Then
                retrievedKeys.size shouldBe 3
                keys.forEach { (discordId, publicKey) ->
                    retrievedKeys[discordId] shouldBe publicKey
                }
            }
        }
        
        it("should update existing moderator public key") {
            runBlocking {
                // Given
                val discordId = "123456789012345678"
                val originalKey = "0x1111111111111111111111111111111111111111111"
                val updatedKey = "0x9999999999999999999999999999999999999999999"
                
                repository.saveModeratorPublicKey(discordId, originalKey)
                
                // When
                repository.saveModeratorPublicKey(discordId, updatedKey)
                val retrievedKey = repository.getModeratorPublicKey(discordId)
                
                // Then
                retrievedKey shouldBe updatedKey
            }
        }
        
        it("should delete moderator public key") {
            runBlocking {
                // Given
                val discordId = "123456789012345678"
                val publicKey = "0x1234567890abcdef1234567890abcdef1234567890"
                
                repository.saveModeratorPublicKey(discordId, publicKey)
                
                // When
                val deleted = repository.deleteModeratorPublicKey(discordId)
                val retrievedKey = repository.getModeratorPublicKey(discordId)
                
                // Then
                deleted shouldBe true
                retrievedKey shouldBe null
            }
        }
        
        it("should return false when deleting non-existent moderator public key") {
            runBlocking {
                // Given
                val discordId = "999999999999999999"
                
                // When
                val deleted = repository.deleteModeratorPublicKey(discordId)
                
                // Then
                deleted shouldBe false
            }
        }
        
        it("should delete all moderator public keys") {
            runBlocking {
                // Given
                val keys = mapOf(
                    "123456789012345678" to "0x1111111111111111111111111111111111111111111",
                    "234567890123456789" to "0x2222222222222222222222222222222222222222222"
                )
                
                keys.forEach { (discordId, publicKey) ->
                    repository.saveModeratorPublicKey(discordId, publicKey)
                }
                
                // When
                repository.deleteAllModeratorPublicKeys()
                val retrievedKeys = repository.getAllModeratorPublicKeys()
                
                // Then
                retrievedKeys.size shouldBe 0
            }
        }
    }
    
    describe("Health check operations") {
        
        it("should return healthy status when database is accessible") {
            runBlocking {
                // When
                val healthStatus = repository.healthCheck()
                
                // Then
                healthStatus.isHealthy shouldBe true
                healthStatus.error shouldBe null
            }
        }
    }
    
    describe("Error handling") {
        
        it("should handle invalid Discord configuration gracefully") {
            runBlocking {
                // Given
                val invalidConfig = DiscordConfiguration(
                    botToken = "", // Invalid: empty
                    shadowCopyChannelId = "invalid", // Invalid: not a snowflake
                    useKoogClassifier = true,
                    maxMessageLength = 2000,
                    commandPrefix = "!",
                    adminRoleId = null,
                    moderatorRoleId = null,
                    koogClassifierEnabled = true,
                    koogClassifierProvider = "openrouter",
                    koogClassifierModel = "test-model",
                    koogClassifierConfidenceThreshold = 0.7,
                    koogClassifierTimeoutMs = 5000
                )
                
                // When/Then
                shouldThrow<IllegalArgumentException> {
                    repository.saveDiscordConfiguration(invalidConfig)
                }
            }
        }
    }
})