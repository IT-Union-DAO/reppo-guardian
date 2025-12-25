package su.dunkan.reppo.ai

import ai.koog.agents.core.agent.functionalStrategy
import ai.koog.agents.core.dsl.extension.asAssistantMessage
import ai.koog.agents.core.dsl.extension.requestLLM
import ai.koog.prompt.executor.clients.openrouter.OpenRouterModels
import ai.koog.prompt.executor.llms.all.simpleOpenRouterExecutor
import ai.koog.prompt.executor.model.PromptExecutor
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.db.SettingKeys
import su.dunkan.reppo.db.repository.SettingsRepository

/**
 * Component responsible for evaluating Discord messages for scam content using an LLM.
 *
 * The evaluator uses OpenRouter API to send messages to an LLM and determine if they
 * are scam, safe, or if the LLM is unsure. It caches the executor to avoid recreating
 * connections for each evaluation.
 *
 * @property settingsRepository Repository for accessing OpenRouter API key settings
 */
@Single
class MessageEvaluator(
    private val settingsRepository: SettingsRepository
) {
    private val logger = KotlinLogging.logger {}

    // Cache the executor to avoid recreating it for each evaluation
    private var cachedExecutor: Pair<String, PromptExecutor>? = null

    /**
     * System prompt for the scam detection AI.
     * This prompt is sent to the LLM to establish its role and behavior.
     */
    private val SYSTEM_PROMPT = """
        You are a Discord scam detection AI assistant which recognizes Web3 scam messages..
        Your task is to analyze Discord messages and determine if they are scam/spam.
        
        Respond with ONLY ONE WORD:
        - SCAM: If message is clearly scam, spam, phishing, or malicious
        - SAFE: If message is legitimate and safe
        - UNSURE: If you cannot determine with confidence
        
        Consider these scam indicators:
        - Suspicious links or shortened URLs
        - DM for free giveaways
        - Fake giveaway announcements
        - Impersonation attempts
        - Urgent requests for personal information
        - "Too good to be true" offers
        - Messages asking to DM for prizes/money
        
        Respond with exactly one word: SCAM, SAFE, or UNSURE.
    """.trimIndent()

    /**
     * Evaluates a Discord message to determine if it's scam content.
     *
     * @param guildId The Discord guild ID where the message was posted
     * @param messageText The text content of the message to evaluate
     * @return EvaluationResult containing the verdict, raw response, prompt sent, and model name
     */
    suspend fun evaluate(guildId: String, messageText: String): EvaluationResult {
        logger.debug { "Evaluating message: guildId=$guildId, length=${messageText.length}" }

        // Load the OpenRouter API key from settings
        val apiKey = settingsRepository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)
            ?: throw IllegalStateException("OpenRouter API key not configured for guild $guildId")

        // Get or create the executor with the API key
        val executor = getOrCreateExecutor(apiKey)

        // Create the AI agent with functional strategy
        val agent = _root_ide_package_.ai.koog.agents.core.agent.AIAgent<String, String>(
            systemPrompt = SYSTEM_PROMPT,
            promptExecutor = executor,
            llmModel = OpenRouterModels.Qwen2_5,
            strategy = functionalStrategy { input ->
                val response = requestLLM(input)
                response.asAssistantMessage().content
            }
        )

        // Build the prompt with the user's message
        val prompt = messageText

        // Execute the evaluation
        val rawResponse = agent.run(prompt)

        // Parse the response into a verdict
        val verdict = parseVerdict(rawResponse)

        logger.info { "Message evaluated: guildId=$guildId, verdict=$verdict" }

        return EvaluationResult(
            verdict = verdict,
            rawResponse = rawResponse,
            prompt = SYSTEM_PROMPT + "\n\nUser message: $prompt",
            modelName = OpenRouterModels.Qwen2_5.id
        )
    }

    /**
     * Gets a cached executor or creates a new one if the API key has changed.
     *
     * @param apiKey The OpenRouter API key to use for the executor
     * @return A PromptExecutor instance
     */
    private suspend fun getOrCreateExecutor(apiKey: String): PromptExecutor {
        val cached = cachedExecutor
        return if (cached != null && cached.first == apiKey) {
            logger.debug { "Using cached executor" }
            cached.second
        } else {
            logger.debug { "Creating new executor for API key" }
            val executor = simpleOpenRouterExecutor(apiKey)
            cachedExecutor = Pair(apiKey, executor)
            executor
        }
    }

    /**
     * Parses the LLM response into a ScamVerdict.
     *
     * @param response The raw response from the LLM
     * @return The corresponding ScamVerdict, defaulting to UNSURE for unknown responses
     */
    private fun parseVerdict(response: String): ScamVerdict {
        val trimmedResponse = response.trim().uppercase()
        val verdict = when (trimmedResponse) {
            "SCAM" -> ScamVerdict.SCAM
            "SAFE" -> ScamVerdict.SAFE
            "UNSURE" -> ScamVerdict.UNSURE
            else -> {
                logger.warn { "Unknown LLM response '$response', defaulting to UNSURE" }
                ScamVerdict.UNSURE
            }
        }
        return verdict
    }
}

/**
 * Data class representing the result of a message evaluation.
 *
 * @property verdict The LLM's verdict (SCAM, SAFE, or UNSURE)
 * @property rawResponse The raw response string from the LLM
 * @property prompt The complete prompt that was sent to the LLM
 * @property modelName The name of the LLM model used for evaluation
 */
data class EvaluationResult(
    val verdict: ScamVerdict,
    val rawResponse: String,
    val prompt: String,
    val modelName: String
)