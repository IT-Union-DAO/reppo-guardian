# Settings Caching Design

## Context
The Reppo Guardian bot currently retrieves settings from the database for each operation that requires them, such as message evaluation. This leads to unnecessary database load, especially since settings data (like LLM API keys) doesn't change frequently but is accessed often.

## Problem
The MessageEvaluator component needs to retrieve the OpenRouter API key for each message evaluation to configure the LLM model. With potentially hundreds or thousands of messages being evaluated per minute, this creates a significant database load.

## Solution Approach
Instead of creating a custom caching solution, we'll leverage the kordlib/cache library that's already integrated into the project. This library provides a robust, well-tested caching mechanism that we can adapt for our SettingsTable data.

## Design Details

### Cache Structure
We'll create a cache that stores settings by a composite key of `guildId_settingKey`. This approach allows for:
- Efficient retrieval of specific settings for a guild
- Easy invalidation when settings are updated
- Simple memory management

### Cache Implementation
The cache will be implemented using kordlib/cache abstractions:
- Use `DataCache` as the base caching structure
- Implement cache entries for settings data
- Use LRU (Least Recently Used) eviction policy to prevent memory leaks

### Integration with SettingsRepository
The existing SettingsRepository will be modified to:
1. Check the cache first when retrieving settings
2. Fall back to database retrieval if not in cache
3. Populate the cache with retrieved data
4. Invalidate cache entries when settings are updated

### Cache Invalidation
Cache invalidation will occur when:
- A setting is updated via `upsertSetting`
- A setting is deleted via `deleteSetting`

This ensures data consistency between the database and cache.

### MessageEvaluator Integration
The MessageEvaluator component will automatically benefit from caching since it uses the SettingsRepository for retrieving settings. No changes are needed in the MessageEvaluator itself.

## Benefits
1. **Performance**: Reduced database queries for frequently accessed settings
2. **Scalability**: Better handling of high message volumes
3. **Consistency**: Built-in cache invalidation ensures data consistency
4. **Maintainability**: Leveraging existing kordlib/cache infrastructure

## Risks & Mitigations
1. **Memory Usage**: Cache size could grow indefinitely
   - Mitigation: Use LRU eviction policy with reasonable limits

2. **Data Consistency**: Risk of stale data if cache isn't properly invalidated
   - Mitigation: Implement robust cache invalidation on all update operations

3. **Complexity**: Adding caching increases system complexity
   - Mitigation: Leverage well-tested kordlib/cache library and keep integration minimal

## Implementation Considerations
1. The cache should be configurable (size limits, eviction policies)
2. Cache hits/misses should be logged for monitoring
3. The solution should be transparent to existing code (minimal changes required)
4. Error handling should gracefully fall back to database access if cache fails