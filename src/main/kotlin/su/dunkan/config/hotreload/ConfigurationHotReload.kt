package su.dunkan.config.hotreload

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.config.*
import kotlinx.coroutines.*
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.config.yaml.YamlConfigurationBindings
import su.dunkan.exceptions.ConfigurationException
import su.dunkan.exceptions.ExceptionCategory
import su.dunkan.exceptions.ExceptionSeverity
import java.io.File
import java.nio.file.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private val logger = KotlinLogging.logger {}

/**
 * Provides hot-reload capabilities for configuration changes.
 * Monitors configuration files and applies changes without application restart.
 */
class ConfigurationHotReload(
    private val configPath: String = "src/main/resources/application.yaml",
    private val reloadIntervalMs: Long = 5000
) {
    private val isRunning = AtomicBoolean(false)
    private val currentConfiguration = AtomicReference<ApplicationConfiguration?>(null)
    private val reloadListeners = ConcurrentHashMap<String, List<ConfigurationReloadListener>>()
    private val watchService: WatchService = FileSystems.getDefault().newWatchService()
    private val coroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    private var watchJob: Job? = null
    private var configDirectory: Path? = null
    private var configFileName: String? = null
    
    /**
     * Starts the hot-reload monitoring.
     */
    fun startMonitoring(initialConfig: ApplicationConfiguration) {
        if (isRunning.compareAndSet(false, true)) {
            logger.info { "Starting configuration hot-reload monitoring for $configPath" }
            
            currentConfiguration.set(initialConfig)
            
            try {
                setupFileWatcher()
                startWatching()
                
                logger.info { "Configuration hot-reload monitoring started successfully" }
                
            } catch (e: Exception) {
                logger.error(e) { "Failed to start configuration hot-reload monitoring" }
                isRunning.set(false)
                throw ConfigurationException(
                    message = "Failed to start configuration hot-reload monitoring",
                    cause = e,
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.HIGH,
                    recoveryStrategy = "Check file permissions and configuration file path"
                )
            }
        } else {
            logger.warn { "Configuration hot-reload monitoring already running" }
        }
    }
    
    /**
     * Stops the hot-reload monitoring.
     */
    fun stopMonitoring() {
        if (isRunning.compareAndSet(true, false)) {
            logger.info { "Stopping configuration hot-reload monitoring" }
            
            watchJob?.cancel()
            coroutineScope.cancel()
            watchService.close()
            
            logger.info { "Configuration hot-reload monitoring stopped" }
        }
    }
    
    /**
     * Gets the current configuration.
     */
    fun getCurrentConfiguration(): ApplicationConfiguration? {
        return currentConfiguration.get()
    }
    
    /**
     * Adds a listener for configuration reload events.
     */
    fun addReloadListener(category: String, listener: ConfigurationReloadListener) {
        val listeners = reloadListeners.getOrDefault(category, emptyList()).toMutableList()
        listeners.add(listener)
        reloadListeners[category] = listeners
        
        logger.debug { "Added reload listener for category: $category" }
    }
    
    /**
     * Removes a listener for configuration reload events.
     */
    fun removeReloadListener(category: String, listener: ConfigurationReloadListener) {
        val listeners = reloadListeners.getOrDefault(category, emptyList()).toMutableList()
        listeners.remove(listener)
        reloadListeners[category] = listeners
        
        logger.debug { "Removed reload listener for category: $category" }
    }
    
    /**
     * Manually triggers a configuration reload.
     */
    suspend fun triggerReload(): ConfigurationReloadResult {
        logger.info { "Manual configuration reload triggered" }
        
        return try {
            reloadConfiguration()
        } catch (e: Exception) {
            logger.error(e) { "Manual configuration reload failed" }
            ConfigurationReloadResult(
                success = false,
                oldConfiguration = currentConfiguration.get(),
                newConfiguration = null,
                changes = emptyList(),
                error = e.message
            )
        }
    }
    
    /**
     * Gets hot-reload status information.
     */
    fun getHotReloadStatus(): HotReloadStatus {
        return HotReloadStatus(
            isRunning = isRunning.get(),
            configPath = configPath,
            lastReloadTime = null, // Could track this if needed
            listenerCount = reloadListeners.values.sumOf { it.size },
            watchServiceActive = watchJob?.isActive ?: false
        )
    }
    
    private fun setupFileWatcher() {
        val configFile = File(configPath)
        if (!configFile.exists()) {
            throw IllegalArgumentException("Configuration file not found: $configPath")
        }
        
        configDirectory = configFile.parentFile.toPath()
        configFileName = configFile.name
        
        // Register the directory for file change events
        configDirectory?.register(
            watchService,
            StandardWatchEventKinds.ENTRY_MODIFY,
            StandardWatchEventKinds.ENTRY_CREATE
        )
        
        logger.debug { "File watcher setup for directory: ${configDirectory}, file: $configFileName" }
    }
    
    private fun startWatching() {
        watchJob = coroutineScope.launch {
            while (isActive && isRunning.get()) {
                try {
                    val key = watchService.poll(reloadIntervalMs, TimeUnit.MILLISECONDS)
                    
                    if (key != null) {
                        processWatchEvents(key)
                        key.reset()
                    }
                    
                } catch (e: Exception) {
                    logger.error(e) { "Error in configuration file watching" }
                    delay(reloadIntervalMs) // Back off on error
                }
            }
        }
    }
    
    private suspend fun processWatchEvents(key: WatchKey) {
        for (event in key.pollEvents()) {
            val changedFile = event.context() as? Path
            
            if (changedFile?.toString() == configFileName) {
                logger.info { "Configuration file changed: $changedFile" }
                
                // Debounce rapid file changes
                delay(1000)
                
                try {
                    val result = reloadConfiguration()
                    notifyListeners(result)
                    
                    if (result.success) {
                        logger.info { "Configuration reloaded successfully" }
                    } else {
                        logger.warn { "Configuration reload failed: ${result.error}" }
                    }
                    
                } catch (e: Exception) {
                    logger.error(e) { "Failed to reload configuration after file change" }
                }
            }
        }
    }
    
    private suspend fun reloadConfiguration(): ConfigurationReloadResult {
        val oldConfig = currentConfiguration.get()
        
        return try {
            // Load new configuration
            val newConfig = loadNewConfiguration()
            
            // Detect changes
            val changes = detectChanges(oldConfig, newConfig)
            
            // Validate new configuration
            newConfig.validate()
            
            // Update current configuration
            currentConfiguration.set(newConfig)
            
            ConfigurationReloadResult(
                success = true,
                oldConfiguration = oldConfig,
                newConfiguration = newConfig,
                changes = changes
            )
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to reload configuration" }
            ConfigurationReloadResult(
                success = false,
                oldConfiguration = oldConfig,
                newConfiguration = null,
                changes = emptyList(),
                error = e.message
            )
        }
    }
    
    private fun loadNewConfiguration(): ApplicationConfiguration {
        // This would need to be adapted to work with the current Ktor config
        // For now, we'll simulate loading from the updated YAML file
        val configFile = File(configPath)
        val configData = configFile.readText()
        
        // Parse YAML and create ApplicationConfig
        // This is a simplified version - in practice you'd use a proper YAML parser
        // and integrate with Ktor's configuration system
        
        throw NotImplementedError("YAML reloading needs to be integrated with Ktor config system")
    }
    
    private fun detectChanges(oldConfig: ApplicationConfiguration?, newConfig: ApplicationConfiguration): List<ConfigurationChange> {
        if (oldConfig == null) {
            return listOf(
                ConfigurationChange(
                    path = "root",
                    oldValue = null,
                    newValue = "Initial configuration",
                    changeType = ChangeType.ADDED
                )
            )
        }
        
        val changes = mutableListOf<ConfigurationChange>()
        
        // Compare Discord configuration
        if (oldConfig.discordConfiguration.botToken != newConfig.discordConfiguration.botToken) {
            changes.add(
                ConfigurationChange(
                    path = "discord.bot_token",
                    oldValue = "***MASKED***",
                    newValue = "***MASKED***",
                    changeType = ChangeType.MODIFIED
                )
            )
        }
        
        if (oldConfig.discordConfiguration.shadowCopyChannelId != newConfig.discordConfiguration.shadowCopyChannelId) {
            changes.add(
                ConfigurationChange(
                    path = "discord.shadow_copy_channel_id",
                    oldValue = oldConfig.discordConfiguration.shadowCopyChannelId,
                    newValue = newConfig.discordConfiguration.shadowCopyChannelId,
                    changeType = ChangeType.MODIFIED
                )
            )
        }
        
        // Compare LLM configuration
        if (oldConfig.llmConfiguration.model != newConfig.llmConfiguration.model) {
            changes.add(
                ConfigurationChange(
                    path = "llm.model",
                    oldValue = oldConfig.llmConfiguration.model,
                    newValue = newConfig.llmConfiguration.model,
                    changeType = ChangeType.MODIFIED
                )
            )
        }
        
        // Compare logging configuration
        if (oldConfig.loggingConfiguration.logLevel != newConfig.loggingConfiguration.logLevel) {
            changes.add(
                ConfigurationChange(
                    path = "logging.log_level",
                    oldValue = oldConfig.loggingConfiguration.logLevel,
                    newValue = newConfig.loggingConfiguration.logLevel,
                    changeType = ChangeType.MODIFIED
                )
            )
        }
        
        // Compare database configuration
        if (oldConfig.databaseConfiguration.jdbcUrl != newConfig.databaseConfiguration.jdbcUrl) {
            changes.add(
                ConfigurationChange(
                    path = "database.jdbc_url",
                    oldValue = oldConfig.databaseConfiguration.jdbcUrl,
                    newValue = newConfig.databaseConfiguration.jdbcUrl,
                    changeType = ChangeType.MODIFIED
                )
            )
        }
        
        return changes
    }
    
    private suspend fun notifyListeners(result: ConfigurationReloadResult) {
        if (!result.success) {
            // Notify error listeners
            reloadListeners["error"]?.forEach { listener ->
                try {
                    listener.onConfigurationReload(result)
                } catch (e: Exception) {
                    logger.error(e) { "Error notifying reload listener" }
                }
            }
            return
        }
        
        // Categorize changes and notify appropriate listeners
        val changesByCategory = result.changes.groupBy { change ->
            when {
                change.path.startsWith("discord.") -> "discord"
                change.path.startsWith("llm.") -> "llm"
                change.path.startsWith("logging.") -> "logging"
                change.path.startsWith("database.") -> "database"
                else -> "general"
            }
        }
        
        changesByCategory.forEach { (category, changes) ->
            reloadListeners[category]?.forEach { listener ->
                try {
                    listener.onConfigurationReload(result)
                } catch (e: Exception) {
                    logger.error(e) { "Error notifying reload listener for category: $category" }
                }
            }
        }
        
        // Notify general listeners
        reloadListeners["all"]?.forEach { listener ->
            try {
                listener.onConfigurationReload(result)
            } catch (e: Exception) {
                logger.error(e) { "Error notifying general reload listener" }
            }
        }
    }
}

/**
 * Interface for configuration reload event listeners.
 */
fun interface ConfigurationReloadListener {
    suspend fun onConfigurationReload(result: ConfigurationReloadResult)
}

/**
 * Result of a configuration reload operation.
 */
data class ConfigurationReloadResult(
    val success: Boolean,
    val oldConfiguration: ApplicationConfiguration?,
    val newConfiguration: ApplicationConfiguration?,
    val changes: List<ConfigurationChange>,
    val error: String? = null
)

/**
 * Represents a single configuration change.
 */
data class ConfigurationChange(
    val path: String,
    val oldValue: Any?,
    val newValue: Any?,
    val changeType: ChangeType
)

/**
 * Types of configuration changes.
 */
enum class ChangeType {
    ADDED,
    MODIFIED,
    REMOVED
}

/**
 * Hot-reload status information.
 */
data class HotReloadStatus(
    val isRunning: Boolean,
    val configPath: String,
    val lastReloadTime: Long?,
    val listenerCount: Int,
    val watchServiceActive: Boolean
) {
    fun getSummary(): String {
        return when {
            !isRunning -> "Hot-reload not running"
            !watchServiceActive -> "Hot-reload running but watch service inactive"
            else -> "Hot-reload active with $listenerCount listeners"
        }
    }
}

/**
 * Configuration reload manager that coordinates hot-reload functionality.
 */
class ConfigurationReloadManager(
    private val hotReload: ConfigurationHotReload
) {
    private val reloadHistory = mutableListOf<ConfigurationReloadResult>()
    private val maxHistorySize = 100
    
    /**
     * Initializes the reload manager with initial configuration.
     */
    suspend fun initialize(initialConfig: ApplicationConfiguration) {
        hotReload.startMonitoring(initialConfig)
        
        // Add history listener
        hotReload.addReloadListener("history") { result ->
            addToHistory(result)
        }
    }
    
    /**
     * Shuts down the reload manager.
     */
    fun shutdown() {
        hotReload.stopMonitoring()
    }
    
    /**
     * Gets the reload history.
     */
    fun getReloadHistory(): List<ConfigurationReloadResult> {
        return reloadHistory.toList()
    }
    
    /**
     * Gets reload statistics.
     */
    fun getReloadStatistics(): ReloadStatistics {
        val successful = reloadHistory.count { it.success }
        val failed = reloadHistory.size - successful
        
        return ReloadStatistics(
            totalReloads = reloadHistory.size,
            successfulReloads = successful,
            failedReloads = failed,
            successRate = if (reloadHistory.isNotEmpty()) successful.toDouble() / reloadHistory.size else 0.0,
            lastReloadTime = reloadHistory.lastOrNull()?.let { System.currentTimeMillis() },
            averageChangesPerReload = if (reloadHistory.isNotEmpty()) {
                reloadHistory.map { it.changes.size }.average()
            } else 0.0
        )
    }
    
    private fun addToHistory(result: ConfigurationReloadResult) {
        reloadHistory.add(result)
        
        // Trim history if it gets too large
        while (reloadHistory.size > maxHistorySize) {
            reloadHistory.removeAt(0)
        }
    }
}

/**
 * Reload statistics for monitoring.
 */
data class ReloadStatistics(
    val totalReloads: Int,
    val successfulReloads: Int,
    val failedReloads: Int,
    val successRate: Double,
    val lastReloadTime: Long?,
    val averageChangesPerReload: Double
)