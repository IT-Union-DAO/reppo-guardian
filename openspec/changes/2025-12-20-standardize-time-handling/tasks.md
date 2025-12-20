# Tasks: Standardize Time Handling

## Task List

1. **Add kotlinx-datetime dependency**
   - Add kotlinx-datetime to build.gradle.kts
   - Verify the dependency is correctly added

2. **Create custom column type**
   - Implement InstantMillisColumnType
   - Place in appropriate package (su.dunkan.reppo.dal.db)
   - Add necessary imports

3. **Create DSL helper**
   - Implement instantMillis extension function
   - Place in appropriate package (su.dunkan.reppo.dal.db)
   - Add necessary imports

4. **Create database migration script**
   - Create migration script to handle existing timestamp data
   - Ensure backward compatibility during migration

5. **Update ScamLogTable**
   - Replace timestamp column with instantMillis
   - Replace actionTimestamp column with instantMillis
   - Update any related code

6. **Update SettingsTable**
   - Replace createdAt column with instantMillis
   - Replace updatedAt column with instantMillis
   - Update any related code

7. **Update SettingCodesTable**
   - Replace updatedAt column with instantMillis
   - Update any related code

8. **Update ScamLogRepository**
   - Replace OffsetDateTime with Instant
   - Update function signatures and implementations
   - Update imports

9. **Update SettingsRepository**
   - Replace OffsetDateTime with Instant
   - Update function signatures and implementations
   - Update imports

10. **Update any other references**
    - Search for and update any other references to OffsetDateTime
    - Update imports throughout the codebase

11. **Run tests**
    - Ensure all existing tests pass
    - Add new tests for the custom column type
    - Verify migration works correctly

12. **Performance testing**
    - Verify performance improvements with new time handling
    - Compare query times before and after migration

13. **Documentation updates**
    - Update any relevant documentation
    - Add comments to explain the new time handling approach