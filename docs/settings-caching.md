# Settings Caching Documentation

## Overview

The Settings Caching feature implements an in-memory cache layer for the SettingsRepository to reduce database queries and improve performance. This is particularly important for frequently accessed settings like API keys and LLM model configurations.

## Cache Implementation Details

### Cache Structure

The cache is implemented as a thread-safe in-memory data structure with the following characteristics:

- **Thread Safety**: Uses ConcurrentHashMap for thread-safe operations
- **Time-based Expiration**: Entries expire after 5 minutes by default
- **LRU Eviction**: Least Recently Used entries are evicted when cache reaches maximum size
- **Maximum Size**: Default limit of 1000 entries to prevent memory exhaustion

### Cache Key Format

Cache keys are composed of:
```
{guildId}_{settingKeyId}
```

This ensures guild-specific settings isolation.

### Cache Operations

1. **Get**: Retrieves value from cache if exists and not expired
2. **Put**: Stores value in cache with timestamp
3. **Evict**: Removes specific entry from cache
4. **Clear**: Removes all entries from cache

## SettingsRepository Integration

The SettingsRepository has been enhanced with caching capabilities:

### Get Setting with Cache
```kotlin
fun getSetting(guildId: String, settingKey: Long): String?
```

1. Creates cache key from guildId and settingKey
2. Checks cache first for existing entry
3. If cache hit, returns cached value
4. If cache miss, fetches from database
5. Stores database result in cache
6. Returns value

### Update Setting with Cache Invalidation
```kotlin
fun upsertSetting(guildId: String, settingKey: Long, value: String)
```

1. Creates cache key from guildId and settingKey
2. Invalidates cache entry for this key
3. Performs database upsert operation
4. Encrypts sensitive settings automatically

### Delete Setting with Cache Invalidation
```kotlin
fun deleteSetting(guildId: String, settingKey: Long): Boolean
```

1. Creates cache key from guildId and settingKey
2. Invalidates cache entry for this key
3. Performs database delete operation

## Security Considerations

- Sensitive settings remain encrypted even in cache
- Cache entries are properly invalidated when settings change
- No sensitive data is logged

## Performance Benefits

- Expected reduction of 80%+ in settings-related database queries
- Improved response times for message evaluation
- Reduced database load under high traffic

## Configuration

The cache can be configured with custom parameters:

```kotlin
val cache = SettingsCache<String>(
    maxSize = 1000,        // Maximum number of entries
    expirationTime = 5.minutes  // Time after which entries expire
)
```

## Cache Statistics

The cache provides monitoring capabilities through statistics:

```kotlin
data class CacheStats(
    val size: Int,          // Current number of entries
    val expiredCount: Int,  // Number of expired entries
    val maxSize: Int        // Maximum cache size
)
```

## Usage Examples

### Basic Cache Usage
```kotlin
val cache = SettingsCache<String>()
cache.put("key1", "value1")
val value = cache.get("key1")  // Returns "value1"
```

### SettingsRepository Usage
```kotlin
// Get setting (automatically uses cache)
val apiKey = repository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)

// Set setting (automatically invalidates cache)
repository.upsertSetting(guildId, SettingKeys.OPENROUTER_API_KEY, "sk_or_...")
```