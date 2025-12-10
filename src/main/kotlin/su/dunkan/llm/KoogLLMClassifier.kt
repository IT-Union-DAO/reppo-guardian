package su.dunkan.llm

import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.openrouter.OpenRouterLLMClient
import ai.koog.prompt.executor.llms.SingleLLMPromptExecutor
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.model.MessageClassification
import su.dunkan.model.ScamVerdict
import kotlin.system.measureTimeMillis

private val logger = KotlinLogging.logger {}

/**
 * LLM classifier using Koog OpenRouter client directly.
 * Uses direct client approach instead of predefined models to avoid import issues.
 * Maintains MessageClassification interface for backward compatibility.
 * Updated to use dependency injection and configuration management.
 */
class KoogLLMClassifier : MessageClassifierInterface {
    private val openRouterClient: OpenRouterLLMClient
    private val promptExecutor: SingleLLMPromptExecutor
    private val modelName: String
    private val configuration: ApplicationConfiguration?
    
    // Required prompt from README.md
    private val systemPrompt = """
        You are a classifier of Discord spam and scam messages.
        Classify the following message as SCAM, SAFE, or UNSURE.
        
        A SCAM message includes:
        - DM spam
        - suspicious or shady links
        - "message me", "DM me"
        - giveaway announcements
        - impersonation attempts
        - voucher or airdrop spam
        - wallet-draining bait
        - social engineering attempts
        
        Return ONLY one word: SCAM, SAFE, or UNSURE.
    """.trimIndent()
    
    /**
     * Creates KoogLLMClassifier with default environment variables.
     * Kept for backward compatibility but should be replaced with DI constructor.
     * @deprecated Use constructor with ApplicationConfiguration instead
     */
    @Deprecated("Use constructor with ApplicationConfiguration instead")
    constructor() {
        val apiKey = System.getenv("OPENROUTER_API_KEY") 
            ?: error("OPENROUTER_API_KEY not set")
        this.openRouterClient = OpenRouterLLMClient(apiKey)
        this.promptExecutor = SingleLLMPromptExecutor(openRouterClient)
        this.modelName = "mistralai/mistral-nemo"
        this.configuration = null
        
        logger.info { "KoogLLMClassifier initialized with model: $modelName (legacy mode)" }
    }
    
    /**
     * Creates KoogLLMClassifier with injected configuration.
     * Preferred constructor for dependency injection.
     */
    constructor(configuration: ApplicationConfiguration) {
        val apiKey = configuration.llmConfiguration.apiKey
            ?: error("LLM API key not configured")
        
        this.openRouterClient = OpenRouterLLMClient(apiKey)
        this.promptExecutor = SingleLLMPromptExecutor(openRouterClient)
        this.modelName = configuration.llmConfiguration.model
        this.configuration = configuration
        
        logger.info { "KoogLLMClassifier initialized with model: $modelName (DI mode)" }
    }
    
    /**
     * Classifies a Discord message using Koog OpenRouter client.
     * Returns MessageClassification for backward compatibility.
     */
    override suspend fun classifyMessage(message: String): MessageClassification {
        return try {
            var response: String
            val latency = measureTimeMillis {
                // Create prompt for this specific message
                val prompt = createScamClassificationPrompt(message)
                
                // Create a basic LLModel for GPT-4o
                val model = ai.koog.prompt.llm.LLModel(
                    provider = ai.koog.prompt.llm.LLMProvider.OpenRouter,
                    id = modelName,
                    capabilities = listOf(
                        ai.koog.prompt.llm.LLMCapability.Temperature
                    ),
                    contextLength = 128_000
                )
                
                // Execute prompt with Koog OpenRouter client
                val executionResult = promptExecutor.execute(prompt, model)
                // executionResult is a list of messages, join them together
                response = executionResult.joinToString("") { msg -> msg.content }
            }
            
            // Parse Koog response to ScamVerdict
            val verdict = parseVerdict(response)
            
            logger.debug { "Message classified as $verdict by $modelName in ${latency}ms" }
            
            MessageClassification(
                verdict = verdict,
                prompt = systemPrompt,
                rawResponse = response,
                modelName = modelName,
                latencyMs = latency
            )
        } catch (e: Exception) {
            logger.error(e) { "Classification failed: ${e.message}" }
            // Default to UNSURE for safety
            MessageClassification(
                verdict = ScamVerdict.UNSURE,
                prompt = systemPrompt,
                rawResponse = "Error: ${e.message}",
                modelName = modelName,
                latencyMs = 0
            )
        }
    }
    
    /**
     * Creates prompt for scam classification with user message.
     */
    private fun createScamClassificationPrompt(message: String) = prompt("scam-classification") {
        system(systemPrompt)
        user("Message: $message")
    }
    
    /**
     * Parses Koog response to ScamVerdict enum.
     * Handles unexpected responses gracefully.
     */
    private fun parseVerdict(response: String): ScamVerdict {
        return when (response.uppercase().trim()) {
            "SCAM" -> ScamVerdict.SCAM
            "SAFE" -> ScamVerdict.SAFE
            "UNSURE" -> ScamVerdict.UNSURE
            else -> {
                logger.warn { "Unexpected LLM response: $response, defaulting to UNSURE" }
                ScamVerdict.UNSURE
            }
        }
    }
}