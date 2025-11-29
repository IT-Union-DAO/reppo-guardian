package su.dunkan.llm

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.headers
import su.dunkan.model.ScamVerdict
import kotlin.system.measureTimeMillis

private val logger = KotlinLogging.logger {}

/**
 * LLM classifier using direct HTTP calls to OpenRouter with MistralAI/Mistral-Nemo.
 * Classifies Discord messages as SCAM, SAFE, or UNSURE.
 */
class LLMClassifier : MessageClassifierInterface {
    private val httpClient: HttpClient
    private val objectMapper = ObjectMapper().registerKotlinModule()
    private val modelName = "mistralai/mistral-nemo"
    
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

    init {
        try {
            val apiKey = System.getenv("OPENROUTER_API_KEY") ?: error("OPENROUTER_API_KEY not set")
            val baseUrl = System.getenv("OPENROUTER_BASE_URL") ?: "https://openrouter.ai/api/v1"
            
            httpClient = HttpClient(CIO) {
                install(ContentNegotiation)
                install(Logging) {
                    logger = logger
                    level = io.ktor.client.plugins.logging.LogLevel.INFO
                }
            }
                
            logger.info { "LLM Classifier initialized with model: $modelName" }
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to initialize LLM Classifier: ${e.message}" }
            throw e
        }
    }

    /**
     * Classifies a Discord message using Mistral-Nemo.
     */
    override suspend fun classifyMessage(message: String): MessageClassification {
        return try {
            var response: String
            val latency = measureTimeMillis {
                response = performClassification(message)
            }
            
            val verdict = parseVerdict(response)
            logger.debug { "Message classified as $verdict in ${latency}ms" }
            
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
     * Performs the actual LLM classification request.
     */
    private suspend fun performClassification(message: String): String {
        val apiKey = System.getenv("OPENROUTER_API_KEY") ?: error("OPENROUTER_API_KEY not set")
        val baseUrl = System.getenv("OPENROUTER_BASE_URL") ?: "https://openrouter.ai/api/v1"
        
        val requestBody = mapOf(
            "model" to modelName,
            "messages" to listOf(
                mapOf(
                    "role" to "system",
                    "content" to systemPrompt
                ),
                mapOf(
                    "role" to "user",
                    "content" to "Message: $message"
                )
            ),
            "temperature" to 0.1,
            "max_tokens" to 10
        )
        
        val response = httpClient.post("$baseUrl/chat/completions") {
            headers {
                append("Authorization", "Bearer $apiKey")
                append("Content-Type", "application/json")
            }
            setBody(objectMapper.writeValueAsString(requestBody))
        }
        
        if (response.status != HttpStatusCode.OK) {
            throw Exception("OpenRouter API error: ${response.status}")
        }
        
        val responseBody = objectMapper.readTree(response.bodyAsText())
        return responseBody.get("choices").first().get("message").get("content").asText()
    }

    /**
     * Parses LLM response into ScamVerdict enum.
     */
    private fun parseVerdict(response: String): ScamVerdict {
        return when (response.uppercase()) {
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

/**
 * Represents the result of message classification.
 */
data class MessageClassification(
    val verdict: ScamVerdict,
    val prompt: String,
    val rawResponse: String,
    val modelName: String,
    val latencyMs: Long
)