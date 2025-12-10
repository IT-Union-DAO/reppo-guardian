package su.dunkan.migration

import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.exceptions.ConfigurationException
import su.dunkan.exceptions.ExceptionCategory
import su.dunkan.exceptions.ExceptionSeverity
import java.io.File
import java.nio.file.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private val logger = KotlinLogging.logger {}

/**
 * Comprehensive backup system for configuration files.
 * Provides automated backup creation, restoration, and management.
 */
class ConfigurationBackupSystem(
    private val backupDirectory: String = "migrations/backups"
) {
    
    private val backupDir = Path(backupDirectory)
    private val timestampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    
    init {
        // Ensure backup directory exists
        Files.createDirectories(backupDir)
    }
    
    /**
     * Creates a backup of configuration files.
     */
    fun createBackup(
        configFiles: List<String>,
        backupName: String? = null,
        compress: Boolean = true
    ): BackupResult {
        val timestamp = LocalDateTime.now().format(timestampFormatter)
        val backupName = backupName ?: "config_backup_$timestamp"
        
        logger.info { "Creating backup: $backupName" }
        
        return try {
            // Validate input files
            val existingFiles = configFiles.map { File(it) }.filter { it.exists() }
            if (existingFiles.isEmpty()) {
                throw ConfigurationException(
                    message = "No configuration files found to backup",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.HIGH,
                    recoveryStrategy = "Check configuration file paths and permissions"
                )
            }
            
            val backupPath = if (compress) {
                createCompressedBackup(existingFiles, backupName)
            } else {
                createDirectoryBackup(existingFiles, backupName)
            }
            
            // Create backup metadata
            val metadata = BackupMetadata(
                name = backupName,
                timestamp = LocalDateTime.now(),
                files = existingFiles.map { it.absolutePath },
                compressed = compress,
                size = Files.size(backupPath),
                checksum = calculateChecksum(backupPath)
            )
            
            saveBackupMetadata(backupName, metadata)
            
            logger.info { "Backup created successfully: $backupPath" }
            
            BackupResult(
                success = true,
                backupPath = backupPath.toString(),
                backupName = backupName,
                metadata = metadata,
                message = "Backup created successfully"
            )
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to create backup: $backupName" }
            
            BackupResult(
                success = false,
                backupName = backupName,
                error = e.message,
                cause = e
            )
        }
    }
    
    /**
     * Restores configuration from a backup.
     */
    fun restoreBackup(
        backupName: String,
        targetDirectory: String = ".",
        overwrite: Boolean = false
    ): RestoreResult {
        logger.info { "Restoring backup: $backupName" }
        
        return try {
            // Load backup metadata
            val metadata = loadBackupMetadata(backupName)
                ?: throw ConfigurationException(
                    message = "Backup metadata not found: $backupName",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.HIGH,
                    recoveryStrategy = "Check backup name and directory"
                )
            
            val backupPath = if (metadata.compressed) {
                backupDir.resolve("$backupName.zip")
            } else {
                backupDir.resolve(backupName)
            }
            
            if (!Files.exists(backupPath)) {
                throw ConfigurationException(
                    message = "Backup file not found: $backupPath",
                    category = ExceptionCategory.CONFIGURATION,
                    severity = ExceptionSeverity.HIGH,
                    recoveryStrategy = "Check backup file existence"
                )
            }
            
            // Verify backup integrity
            val currentChecksum = calculateChecksum(backupPath)
            if (currentChecksum != metadata.checksum) {
                throw ConfigurationException(
                    message = "Backup integrity check failed: checksum mismatch",
                    category = ExceptionCategory.SECURITY,
                    severity = ExceptionSeverity.CRITICAL,
                    recoveryStrategy = "Backup may be corrupted, use a different backup"
                )
            }
            
            // Restore files
            val restoredFiles = if (metadata.compressed) {
                restoreFromCompressedBackup(backupPath, targetDirectory, overwrite)
            } else {
                restoreFromDirectoryBackup(backupPath, targetDirectory, overwrite)
            }
            
            logger.info { "Backup restored successfully: $backupName" }
            
            RestoreResult(
                success = true,
                backupName = backupName,
                restoredFiles = restoredFiles,
                metadata = metadata,
                message = "Backup restored successfully"
            )
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to restore backup: $backupName" }
            
            RestoreResult(
                success = false,
                backupName = backupName,
                error = e.message,
                cause = e
            )
        }
    }
    
    /**
     * Lists all available backups.
     */
    fun listBackups(): List<BackupInfo> {
        logger.debug { "Listing available backups" }
        
        return try {
            val backups = mutableListOf<BackupInfo>()
            
            Files.list(backupDir).use { stream ->
                stream.forEach { path ->
                    val fileName = path.fileName.toString()
                    
                    when {
                        fileName.endsWith(".zip") -> {
                            val backupName = fileName.removeSuffix(".zip")
                            val metadata = loadBackupMetadata(backupName)
                            if (metadata != null) {
                                backups.add(
                                    BackupInfo(
                                        name = backupName,
                                        timestamp = metadata.timestamp,
                                        compressed = true,
                                        size = Files.size(path),
                                        fileCount = metadata.files.size
                                    )
                                )
                            }
                        }
                        Files.isDirectory(path) -> {
                            val metadata = loadBackupMetadata(fileName)
                            if (metadata != null) {
                                backups.add(
                                    BackupInfo(
                                        name = fileName,
                                        timestamp = metadata.timestamp,
                                        compressed = false,
                                        size = calculateDirectorySize(path),
                                        fileCount = metadata.files.size
                                    )
                                )
                            }
                        }
                    }
                }
            }
            
            backups.sortedByDescending { it.timestamp }
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to list backups" }
            emptyList()
        }
    }
    
    /**
     * Deletes a backup.
     */
    fun deleteBackup(backupName: String): Boolean {
        logger.info { "Deleting backup: $backupName" }
        
        return try {
            // Load metadata to determine backup type
            val metadata = loadBackupMetadata(backupName)
                ?: return false
            
            val backupPath = if (metadata.compressed) {
                backupDir.resolve("$backupName.zip")
            } else {
                backupDir.resolve(backupName)
            }
            
            // Delete backup file/directory
            if (Files.isDirectory(backupPath)) {
                Files.walk(backupPath)
                    .sorted(Comparator.reverseOrder())
                    .forEach { Files.deleteIfExists(it) }
            } else {
                Files.deleteIfExists(backupPath)
            }
            
            // Delete metadata
            val metadataPath = backupDir.resolve("$backupName.metadata")
            Files.deleteIfExists(metadataPath)
            
            logger.info { "Backup deleted successfully: $backupName" }
            true
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to delete backup: $backupName" }
            false
        }
    }
    
    /**
     * Cleans up old backups based on retention policy.
     */
    fun cleanupOldBackups(retentionDays: Int = 30, keepCount: Int = 10): CleanupResult {
        logger.info { "Cleaning up old backups (retention: $retentionDays days, keep: $keepCount)" }
        
        return try {
            val cutoffDate = LocalDateTime.now().minusDays(retentionDays.toLong())
            val backups = listBackups()
            
            val backupsToDelete = mutableListOf<BackupInfo>()
            
            // Delete backups older than retention period
            backups.filter { it.timestamp.isBefore(cutoffDate) }
                .forEach { backupsToDelete.add(it) }
            
            // Keep only the most recent backups up to keepCount
            val recentBackups = backups.filter { it.timestamp.isAfter(cutoffDate) }
                .sortedByDescending { it.timestamp }
            
            if (recentBackups.size > keepCount) {
                recentBackups.drop(keepCount).forEach { backupsToDelete.add(it) }
            }
            
            val deletedBackups = mutableListOf<String>()
            val failedDeletions = mutableListOf<String>()
            
            backupsToDelete.forEach { backup ->
                if (deleteBackup(backup.name)) {
                    deletedBackups.add(backup.name)
                } else {
                    failedDeletions.add(backup.name)
                }
            }
            
            logger.info { "Cleanup completed. Deleted: ${deletedBackups.size}, Failed: ${failedDeletions.size}" }
            
            CleanupResult(
                success = failedDeletions.isEmpty(),
                deletedBackups = deletedBackups,
                failedDeletions = failedDeletions,
                totalCleaned = deletedBackups.size,
                totalSizeFreed = backupsToDelete.filter { it.name in deletedBackups }
                    .sumOf { it.size }
            )
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to cleanup old backups" }
            
            CleanupResult(
                success = false,
                error = e.message,
                cause = e
            )
        }
    }
    
    /**
     * Validates backup integrity.
     */
    fun validateBackup(backupName: String): ValidationResult {
        logger.info { "Validating backup: $backupName" }
        
        return try {
            val metadata = loadBackupMetadata(backupName)
                ?: return ValidationResult(
                    success = false,
                    error = "Backup metadata not found"
                )
            
            val backupPath = if (metadata.compressed) {
                backupDir.resolve("$backupName.zip")
            } else {
                backupDir.resolve(backupName)
            }
            
            if (!Files.exists(backupPath)) {
                return ValidationResult(
                    success = false,
                    error = "Backup file not found"
                )
            }
            
            // Verify checksum
            val currentChecksum = calculateChecksum(backupPath)
            val checksumValid = currentChecksum == metadata.checksum
            
            // Verify file existence
            val filesExist = metadata.files.all { filePath ->
                if (metadata.compressed) {
                    checkFileInCompressedBackup(backupPath, filePath)
                } else {
                    Files.exists(backupDir.resolve(backupName).resolve(Path(filePath).fileName))
                }
            }
            
            val isValid = checksumValid && filesExist
            
            ValidationResult(
                success = isValid,
                checksumValid = checksumValid,
                filesExist = filesExist,
                metadata = metadata,
                error = if (!isValid) {
                    when {
                        !checksumValid -> "Checksum mismatch - backup may be corrupted"
                        !filesExist -> "Some files are missing from backup"
                        else -> "Unknown validation error"
                    }
                } else null
            )
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to validate backup: $backupName" }
            
            ValidationResult(
                success = false,
                error = e.message
            )
        }
    }
    
    private fun createCompressedBackup(files: List<File>, backupName: String): Path {
        val backupPath = backupDir.resolve("$backupName.zip")
        
        ZipOutputStream(Files.newOutputStream(backupPath)).use { zipOut ->
            files.forEach { file ->
                val entry = ZipEntry(file.name)
                entry.time = file.lastModified()
                zipOut.putNextEntry(entry)
                
                Files.copy(file.toPath(), zipOut)
                
                zipOut.closeEntry()
            }
        }
        
        return backupPath
    }
    
    private fun createDirectoryBackup(files: List<File>, backupName: String): Path {
        val backupPath = backupDir.resolve(backupName)
        Files.createDirectories(backupPath)
        
        files.forEach { file ->
            val targetPath = backupPath.resolve(file.name)
            Files.copy(file.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING)
        }
        
        return backupPath
    }
    
    private fun restoreFromCompressedBackup(
        backupPath: Path,
        targetDirectory: String,
        overwrite: Boolean
    ): List<String> {
        val restoredFiles = mutableListOf<String>()
        val targetDir = Path(targetDirectory)
        
        Files.newInputStream(backupPath).use { input ->
            java.util.zip.ZipInputStream(input).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val filePath = targetDir.resolve(entry.name)
                    
                    if (!overwrite && Files.exists(filePath)) {
                        throw ConfigurationException(
                            message = "File already exists and overwrite is disabled: ${entry.name}",
                            category = ExceptionCategory.CONFIGURATION,
                            severity = ExceptionSeverity.HIGH
                        )
                    }
                    
                    Files.copy(zipIn, filePath, StandardCopyOption.REPLACE_EXISTING)
                    restoredFiles.add(entry.name)
                    
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
        }
        
        return restoredFiles
    }
    
    private fun restoreFromDirectoryBackup(
        backupPath: Path,
        targetDirectory: String,
        overwrite: Boolean
    ): List<String> {
        val restoredFiles = mutableListOf<String>()
        val targetDir = Path(targetDirectory)
        
        Files.list(backupPath).use { stream ->
            stream.forEach { sourcePath ->
                val fileName = sourcePath.fileName.toString()
                val targetPath = targetDir.resolve(fileName)
                
                if (!overwrite && Files.exists(targetPath)) {
                    throw ConfigurationException(
                        message = "File already exists and overwrite is disabled: $fileName",
                        category = ExceptionCategory.CONFIGURATION,
                        severity = ExceptionSeverity.HIGH
                    )
                }
                
                Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING)
                restoredFiles.add(fileName)
            }
        }
        
        return restoredFiles
    }
    
    private fun saveBackupMetadata(backupName: String, metadata: BackupMetadata) {
        val metadataPath = backupDir.resolve("$backupName.metadata")
        val metadataJson = com.fasterxml.jackson.module.kotlin.jacksonObjectMapper()
            .writeValueAsString(metadata)
        Files.writeString(metadataPath, metadataJson)
    }
    
    private fun loadBackupMetadata(backupName: String): BackupMetadata? {
        return try {
            val metadataPath = backupDir.resolve("$backupName.metadata")
            if (!Files.exists(metadataPath)) {
                return null
            }
            
            val metadataJson = Files.readString(metadataPath)
            com.fasterxml.jackson.module.kotlin.jacksonObjectMapper()
                .readValue(metadataJson, BackupMetadata::class.java)
                
        } catch (e: Exception) {
            logger.error(e) { "Failed to load backup metadata: $backupName" }
            null
        }
    }
    
    private fun calculateChecksum(path: Path): String {
        return Files.newInputStream(path).use { input ->
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            var bytesRead: Int
            
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
            
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
    
    private fun calculateDirectorySize(path: Path): Long {
        return Files.walk(path)
            .filter { Files.isRegularFile(it) }
            .mapToLong { Files.size(it) }
            .sum()
    }
    
    private fun checkFileInCompressedBackup(zipPath: Path, fileName: String): Boolean {
        return try {
            Files.newInputStream(zipPath).use { input ->
                java.util.zip.ZipInputStream(input).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        if (entry.name == fileName) {
                            return true
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                    false
                }
            }
        } catch (e: Exception) {
            false
        }
    }
}

// Data classes for backup system

data class BackupResult(
    val success: Boolean,
    val backupPath: String? = null,
    val backupName: String? = null,
    val metadata: BackupMetadata? = null,
    val message: String? = null,
    val error: String? = null,
    val cause: Throwable? = null
)

data class RestoreResult(
    val success: Boolean,
    val backupName: String,
    val restoredFiles: List<String> = emptyList(),
    val metadata: BackupMetadata? = null,
    val message: String? = null,
    val error: String? = null,
    val cause: Throwable? = null
)

data class CleanupResult(
    val success: Boolean,
    val deletedBackups: List<String> = emptyList(),
    val failedDeletions: List<String> = emptyList(),
    val totalCleaned: Int = 0,
    val totalSizeFreed: Long = 0,
    val error: String? = null,
    val cause: Throwable? = null
)

data class ValidationResult(
    val success: Boolean,
    val checksumValid: Boolean = false,
    val filesExist: Boolean = false,
    val metadata: BackupMetadata? = null,
    val error: String? = null
)

data class BackupInfo(
    val name: String,
    val timestamp: LocalDateTime,
    val compressed: Boolean,
    val size: Long,
    val fileCount: Int
)

data class BackupMetadata(
    val name: String,
    val timestamp: LocalDateTime,
    val files: List<String>,
    val compressed: Boolean,
    val size: Long,
    val checksum: String
)