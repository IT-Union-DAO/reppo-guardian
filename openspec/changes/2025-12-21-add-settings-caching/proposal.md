# Add Settings Caching Using Kord Cache

## Change Summary
Implement caching for SettingsTable data using the kordlib/cache library to improve performance by reducing database queries for frequently accessed settings. The MessageEvaluator component will use this cached data for retrieving LLM model configurations per guild.

## Problem Statement
Currently, the MessageEvaluator component retrieves settings directly from the database for each message evaluation, leading to unnecessary database queries that could impact performance. We need to implement caching to reduce database load while maintaining data consistency.

## Proposed Solution
Implement caching for SettingsTable data using the kordlib/cache library that's already integrated into the project. This approach leverages an existing, well-tested caching solution rather than creating a custom implementation.

## Impact & Benefits
- Reduce database queries for frequently accessed settings
- Improve message evaluation performance
- Leverage existing kordlib/cache infrastructure
- Maintain data consistency through cache invalidation on updates

## Dependencies
- kordlib/kord library (already integrated)
- Existing SettingsRepository component

## Related Specs
- settings-manager specification
- koog-integration specification (for MessageEvaluator usage)

## Implementation Steps
1. Create a cache configuration using kordlib/cache for SettingsTable data
2. Modify SettingsRepository to use the cache for get operations
3. Ensure cache invalidation on setting updates
4. Update MessageEvaluator to leverage the cached settings
5. Add tests to verify caching behavior

## Validation Criteria
- Settings are properly cached and retrieved
- Cache is invalidated when settings are updated
- MessageEvaluator uses cached settings for improved performance
- No regression in existing functionality