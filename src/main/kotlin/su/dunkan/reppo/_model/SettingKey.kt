package su.dunkan.reppo._model

/**
 * Enum representing all possible setting keys in the application.
 * Each key corresponds to an entry in the setting_keys table.
 */
enum class SettingKey(
    val key: Long,
    val description: String,
) {
    // Shadow copy settings
    SHADOW_COPY_CHANNEL_ID(
        1L,
        "Discord channel ID for shadow copy functionality"
    ),

    // LLM settings
    USED_LLM(
        2L,
        "Currently used LLM model for classification"
    ),
    LLM_API_KEY(
        3L,
        "API key for LLM service"
    );

    companion object {
        fun fromKey(key: Long): SettingKey? {
            return entries.find { it.key == key }
        }
    }
}