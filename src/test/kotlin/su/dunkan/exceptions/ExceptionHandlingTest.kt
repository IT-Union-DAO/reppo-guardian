package su.dunkan.exceptions

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.runBlocking
import su.dunkan.config.TestConfiguration
import su.dunkan.database.DatabaseInitializer
import su.dunkan.database.ConfigurationRepository
import su.dunkan.di.ExceptionHandlingModule
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.test.KoinTest
import org.koin.test.get
import org.koin.test.inject

/**
 * Unit tests for exception handling system.
 * Tests exception hierarchy, handling, and recovery strategies.
 */
class ExceptionHandlingTest : DescribeSpec(), KoinTest {
    
    private val exceptionHandler: ExceptionHandler by inject()
    private val configurationRepository: ConfigurationRepository by inject()
    
    override fun beforeTest() {
        startKoin {
            modules(ExceptionHandlingModule)
        }
        
        // Initialize test database
        val testConfig = TestConfiguration.createTestApplicationConfiguration()
        val databaseInitializer = DatabaseInitializer(testConfig.databaseConfiguration)
        databaseInitializer.initialize()
    }
    
    override fun afterTest() {
        stopKoin()
    }
    
    describe("BaseException hierarchy") {
        
        it("should create BaseException with required fields") {
            // Given
            val message = "Test exception"
            val category = ExceptionCategory.CONFIGURATION
            val severity = ExceptionSeverity.HIGH
            val recoveryStrategy = "Test recovery"
            
            // When
            val exception = BaseException(
                message = message,
                category = category,
                severity = severity,
                recoveryStrategy = recoveryStrategy
            )
            
            // Then
            exception.message shouldBe message
            exception.category shouldBe category
            exception.severity shouldBe severity
            exception.recoveryStrategy shouldBe recoveryStrategy
            exception.timestamp shouldNotBe null
            exception.id shouldNotBe null
        }
        
        it("should create BaseException with cause") {
            // Given
            val cause = RuntimeException("Root cause")
            val message = "Wrapped exception"
            
            // When
            val exception = BaseException(
                message = message,
                category = ExceptionCategory.DATABASE,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Test recovery",
                cause = cause
            )
            
            // Then
            exception.message shouldBe message
            exception.cause shouldBe cause
        }
        
        it("should generate unique exception IDs") {
            // Given
            val exception1 = BaseException(
                message = "Exception 1",
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.MEDIUM,
                recoveryStrategy = "Test recovery"
            )
            val exception2 = BaseException(
                message = "Exception 2",
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.MEDIUM,
                recoveryStrategy = "Test recovery"
            )
            
            // Then
            exception1.id shouldNotBe exception2.id
        }
    }
    
    describe("ConfigurationException") {
        
        it("should create ConfigurationException with field name") {
            // Given
            val fieldName = "bot_token"
            val fieldValue = "invalid_token"
            val message = "Invalid bot token"
            
            // When
            val exception = ConfigurationException(
                message = message,
                fieldName = fieldName,
                fieldValue = fieldValue,
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.HIGH,
                recoveryStrategy = "Update bot token"
            )
            
            // Then
            exception.message shouldBe message
            exception.fieldName shouldBe fieldName
            exception.fieldValue shouldBe fieldValue
            exception.category shouldBe ExceptionCategory.CONFIGURATION
            exception.severity shouldBe ExceptionSeverity.HIGH
        }
        
        it("should create ConfigurationException without field name") {
            // Given
            val message = "General configuration error"
            
            // When
            val exception = ConfigurationException(
                message = message,
                category = ExceptionCategory.CONFIGURATION,
                severity = ExceptionSeverity.MEDIUM,
                recoveryStrategy = "Check configuration"
            )
            
            // Then
            exception.message shouldBe message
            exception.fieldName shouldBe null
            exception.fieldValue shouldBe null
        }
    }
    
    describe("DatabaseException") {
        
        it("should create DatabaseException with SQL state") {
            // Given
            val sqlState = "08006"
            val message = "Connection failed"
            val query = "SELECT * FROM users"
            
            // When
            val exception = DatabaseException(
                message = message,
                sqlState = sqlState,
                query = query,
                category = ExceptionCategory.DATABASE,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check database connection"
            )
            
            // Then
            exception.message shouldBe message
            exception.sqlState shouldBe sqlState
            exception.query shouldBe query
            exception.category shouldBe ExceptionCategory.DATABASE
            exception.severity shouldBe ExceptionSeverity.CRITICAL
        }
        
        it("should create DatabaseException without SQL details") {
            // Given
            val message = "Database initialization failed"
            
            // When
            val exception = DatabaseException(
                message = message,
                category = ExceptionCategory.DATABASE,
                severity = ExceptionSeverity.HIGH,
                recoveryStrategy = "Check database configuration"
            )
            
            // Then
            exception.message shouldBe message
            exception.sqlState shouldBe null
            exception.query shouldBe null
        }
    }
    
    describe("ExceptionHandler") {
        
        it("should handle exceptions and log them") {
            runBlocking {
                // Given
                val exception = ConfigurationException(
                    message = "Test configuration error",
                    fieldName = "test_field",
                    fieldValue = "invalid_value",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.MEDIUM,
                    recoveryStrategy = "Update configuration"
                )
                
                // When
                val handled = exceptionHandler.handleException(exception)
                
                // Then
                handled shouldBe true
                
                val metrics = exceptionHandler.getErrorMetrics()
                metrics.totalExceptions shouldBe 1
                metrics.configurationExceptions shouldBe 1
            }
        }
        
        it("should attempt recovery for recoverable exceptions") {
            runBlocking {
                // Given
                val exception = ConfigurationException(
                    message = "Recoverable error",
                    fieldName = "test_field",
                    fieldValue = "invalid_value",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.LOW,
                    recoveryStrategy = "Use default value"
                )
                
                // When
                val handled = exceptionHandler.handleException(exception)
                
                // Then
                handled shouldBe true
                
                val metrics = exceptionHandler.getErrorMetrics()
                metrics.recoveryAttempts shouldBe 1
            }
        }
        
        it("should track error metrics correctly") {
            runBlocking {
                // Given
                val configException = ConfigurationException(
                    message = "Configuration error",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.MEDIUM,
                    recoveryStrategy = "Fix configuration"
                )
                
                val dbException = DatabaseException(
                    message = "Database error",
                    category = ExceptionCategory.DATABASE,
                    severity = ExceptionSeverity.HIGH,
                    recoveryStrategy = "Check database"
                )
                
                // When
                exceptionHandler.handleException(configException)
                exceptionHandler.handleException(dbException)
                
                // Then
                val metrics = exceptionHandler.getErrorMetrics()
                metrics.totalExceptions shouldBe 2
                metrics.configurationExceptions shouldBe 1
                metrics.databaseExceptions shouldBe 1
                metrics.criticalExceptions shouldBe 1 // Database exception with HIGH severity
            }
        }
        
        it("should clear error metrics") {
            runBlocking {
                // Given
                val exception = ConfigurationException(
                    message = "Test error",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.LOW,
                    recoveryStrategy = "Test recovery"
                )
                
                exceptionHandler.handleException(exception)
                
                // When
                exceptionHandler.clearMetrics()
                
                // Then
                val metrics = exceptionHandler.getErrorMetrics()
                metrics.totalExceptions shouldBe 0
                metrics.configurationExceptions shouldBe 0
                metrics.databaseExceptions shouldBe 0
            }
        }
    }
    
    describe("RepositoryDecorator") {
        
        it("should decorate repository with exception handling") {
            runBlocking {
                // Given
                val repository = get<ConfigurationRepository>()
                val decorator = RepositoryDecorator(repository, exceptionHandler)
                val discordConfig = TestConfiguration.createTestDiscordConfiguration()
                
                // When
                decorator.saveDiscordConfiguration(discordConfig)
                val retrievedConfig = decorator.getDiscordConfiguration()
                
                // Then
                retrievedConfig shouldNotBe null
                retrievedConfig!!.botToken shouldBe discordConfig.botToken
            }
        }
        
        it("should handle repository exceptions gracefully") {
            runBlocking {
                // Given
                val repository = get<ConfigurationRepository>()
                val decorator = RepositoryDecorator(repository, exceptionHandler)
                val invalidConfig = TestConfiguration.createTestDiscordConfiguration().copy(
                    botToken = "" // Invalid: empty
                )
                
                // When/Then
                shouldThrow<IllegalArgumentException> {
                    decorator.saveDiscordConfiguration(invalidConfig)
                }
                
                // Exception should be logged
                val metrics = exceptionHandler.getErrorMetrics()
                metrics.totalExceptions > 0 shouldBe true
            }
        }
    }
    
    describe("Recovery strategies") {
        
        it("should register and use recovery strategies") {
            runBlocking {
                // Given
                val testStrategy = object : ExceptionHandler.RecoveryStrategy {
                    override fun recover(exception: BaseException): Boolean {
                        return exception.message?.contains("test", ignoreCase = true) == true
                    }
                }
                
                exceptionHandler.registerRecoveryStrategy("test", testStrategy)
                
                val testException = BaseException(
                    message = "This is a test exception",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.LOW,
                    recoveryStrategy = "Test recovery"
                )
                
                // When
                val recovered = exceptionHandler.attemptRecovery(testException)
                
                // Then
                recovered shouldBe true
            }
        }
        
        it("should handle unknown recovery strategies") {
            runBlocking {
                // Given
                val unknownStrategyException = BaseException(
                    message = "Unknown strategy exception",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.LOW,
                    recoveryStrategy = "unknown_strategy"
                )
                
                // When
                val recovered = exceptionHandler.attemptRecovery(unknownStrategyException)
                
                // Then
                recovered shouldBe false
            }
        }
    }
})