# Design: Settings DAL and Security

## Context

The system needs to:
1. Retrieve settings from database for display in `/help` command
2. Store API keys securely with encryption
3. Restrict admin commands to guild administrators only
4. Hide admin commands from non-admin users in autocomplete

Current constraints:
- Using Exposed ORM with SQLite database
- Discord permissions via Kord library
- Settings stored in `SettingsTable` with foreign key to `SettingCodesTable`

## Goals / Non-Goals

**Goals:**
- Provide type-safe DAL for settings retrieval using Exposed DSL
- Implement encryption for sensitive settings at rest
- Verify admin permissions before command execution
- Filter autocomplete suggestions based on user permissions

**Non-Goals:**
- Full settings management UI (future work)
- Role-based access control beyond admin check
- Settings caching layer (can be added later if needed)

## Decisions

### 1. Settings Repository Pattern

**Decision:** Create `SettingsRepository` as a Koin `@Single` component using Exposed DSL for database access.

**Rationale:**
- Exposed DSL provides type-safe SQL queries familiar to Java developers
- Repository pattern centralizes database access logic
- Koin DI allows easy injection into command handlers
- Follows existing patterns in the codebase (`DatabaseModule`, `DatabaseMigrationService`)

**Implementation:**
```kotlin
@Single
class SettingsRepository(private val database: Database) {
    fun getSetting(guildId: String, settingKey: Long): String? = transaction(database) {
        SettingsTable
            .selectAll()
            .where { 
                (SettingsTable.guildId eq guildId) and 
                (SettingsTable.settingKeyId eq settingKey) 
            }
            .singleOrNull()
            ?.get(SettingsTable.value)
    }
    
    // Additional methods: upsertSetting, deleteSetting
}
```

### 2. Encryption for Sensitive Data

**Decision:** Use AES-256-GCM encryption with a master key stored in environment variables.

**Rationale:**
- AES-256-GCM provides authenticated encryption (prevents tampering)
- Environment-based key follows 12-factor app principles
- Transparent encryption/decryption in repository layer
- Compatible with existing settings table schema

**Alternatives considered:**
- **SQLCipher**: Full database encryption - too heavyweight for single field
- **Asymmetric encryption**: Unnecessary complexity for at-rest encryption
- **Hashing**: One-way only, can't decrypt for API usage

**Implementation approach:**
```kotlin
// Helper functions in repository
private fun encrypt(plaintext: String): String {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    val secretKey = loadMasterKey() // from env var
    cipher.init(Cipher.ENCRYPT_MODE, secretKey)
    val iv = cipher.iv
    val encrypted = cipher.doFinal(plaintext.toByteArray())
    return Base64.encode(iv + encrypted)
}

private fun decrypt(ciphertext: String): String {
    val bytes = Base64.decode(ciphertext)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    val secretKey = loadMasterKey()
    val iv = bytes.sliceArray(0..11) // GCM IV is 12 bytes
    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
    return String(cipher.doFinal(bytes.sliceArray(12 until bytes.size)))
}
```

### 3. Admin Permission Verification

**Decision:** Check `Permission.Administrator` using Kord's permission system in guild member.

**Rationale:**
- Kord provides built-in permission checking via `Member.getPermissions()`
- Administrator permission is standard across Discord
- Guild-specific permissions ensure proper access control

**Implementation:**
```kotlin
// In SettingsCommandHandler
suspend fun isGuildAdmin(event: ChatInputCommandInteractionCreateEvent): Boolean {
    val guildId = event.interaction.data.guildId.value ?: return false
    val member = event.interaction.user.asMember(guildId)
    return member.getPermissions().contains(Permission.Administrator)
}
```

### 4. Permission-Based Autocomplete Filtering

**Decision:** Use Discord's `default_member_permissions` field in command registration to restrict autocomplete to administrators.

**Rationale:**
- Discord API natively supports permission-based command visibility
- No server-side filtering logic needed - Discord handles it
- Aligns with Discord best practices for admin commands
- Prevents non-admins from seeing sensitive commands in autocomplete

**Implementation:**
```kotlin
// In CommandRegistrar, when registering /settings command
input("settings", "Configure bot settings") {
    defaultMemberPermissions = Permissions(Permission.Administrator)
    // ... subcommands
}
```

## Risks / Trade-offs

### Security Risks

**Risk:** Master encryption key exposure in environment variables
- **Mitigation:** Document secure key generation and storage practices
- **Mitigation:** Use secrets management in production (e.g., Docker secrets, Kubernetes secrets)

**Risk:** Timing attacks on decryption
- **Mitigation:** Constant-time comparison for MAC validation in GCM mode
- **Note:** GCM mode provides built-in authentication

### Performance Trade-offs

**Trade-off:** Database query on every `/help` command
- **Impact:** Minimal - single SELECT query per guild
- **Future optimization:** Add in-memory cache with TTL if needed

**Trade-off:** Encryption/decryption overhead
- **Impact:** Negligible for small strings (API keys)
- **Benefit:** Security compliance outweighs performance cost

### Complexity Trade-offs

**Trade-off:** Adding encryption layer increases codebase complexity
- **Benefit:** Industry-standard practice for credential storage
- **Mitigation:** Encapsulate encryption in repository layer only

## Migration Plan

### Phase 1: DAL Implementation
1. Create `SettingsRepository` with Exposed DSL queries
2. Add encryption helper functions
3. Write unit tests for repository CRUD operations
4. Register repository as Koin `@Single` component

### Phase 2: Command Integration
1. Update `HelpCommandHandler` to inject and use repository
2. Add setting key constants (e.g., `AI_MODEL_KEY`, `API_KEY_KEY`)
3. Implement masked API key display (show first 3 chars + asterisks)
4. Add default fallback values when settings not found

### Phase 3: Permission Enforcement
1. Update `CommandRegistrar` to set `defaultMemberPermissions` for `/settings`
2. Add admin check in `SettingsCommandHandler.handle()`
3. Return error message for non-admin users attempting to use `/settings`
4. Add audit logging for permission denials

### Rollback Plan
- Repository changes don't affect existing settings storage
- Encryption is transparent to rest of system
- Permission checks can be disabled via feature flag if needed
- No database schema changes required

## Open Questions

1. **Q:** Should we migrate existing API keys to encrypted format?
   - **A:** Yes, run one-time migration on startup if unencrypted keys detected

2. **Q:** Which encryption library should we use?
   - **A:** Use Java's built-in `javax.crypto` - no external dependency needed
   
3. **Q:** Should we cache decrypted values in memory?
   - **A:** No - decrypt on-demand for security. Add caching only if performance issues arise

4. **Q:** How to handle master key rotation?
   - **A:** Document manual process for v1. Automate in future version if needed

5. **Q:** Should we support multiple admin roles?
   - **A:** Not in this change. Focus on `Administrator` permission only. Future enhancement can add role-based config
