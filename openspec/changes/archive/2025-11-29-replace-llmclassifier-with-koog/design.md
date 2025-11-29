# Design: Replace LLMClassifier with Koog AIAgent Interface

## Architecture Overview

### Current Implementation
```
DiscordBot → LLMClassifier → HTTP Client → OpenRouter API
                                   ↓
                           Manual JSON parsing/error handling
```

### Target Implementation
```
DiscordBot → KoogLLMClassifier → AIAgent → simpleOpenRouterExecutor → OpenRouter API
                                            ↓
                                   Koog error handling/retry logic
```

## Component Design

### 1. KoogLLMClassifier
Replaces current LLMClassifier class while maintaining MessageClassification interface:

```kotlin
class KoogLLMClassifier {
    private val promptExecutor: PromptExecutor
    private val model: LLModel
    
    suspend fun classifyMessage(message: String): MessageClassification {
        val latency = measureTimeMillis {
            // Use Koog's prompt execution with system prompt
            val response = promptExecutor.execute(
                prompt = "scam-classification") {
                    system(systemPrompt)
                    user("Message: $message")
                },
                model = model
            )
            
            // Parse Koog response to ScamVerdict
            parseVerdict(response.content)
        }
        
        return MessageClassification(
            verdict = verdict,
            prompt = systemPrompt,
            rawResponse = response.content,
            modelName = model.id,
            latencyMs = latency
        )
    }
}
```

### 2. Configuration Integration
Update application.yaml to use Koog's configuration format:

```yaml
# Current configuration
llm:
  provider: "openrouter"
  model: "mistralai/mistral-nemo"
  api_key: "${OPENROUTER_API_KEY}"
  base_url: "https://openrouter.ai/api/v1"

# New Koog configuration
koog:
  openrouter:
    apikey: ${OPENROUTER_API_KEY}
    baseUrl: https://openrouter.ai
```

### 3. Model Selection Strategy
Since Mistral-Nemo might not be available in Koog's predefined models:

1. **Primary**: Try `openrouter.mistral-nemo` if available
2. **Fallback 1**: Use `openrouter.claude-3-sonnet` (similar capabilities)
3. **Fallback 2**: Use `openrouter.gpt4o` (widely available)

Model selection logic:
```kotlin
private fun selectBestModel(): LLModel {
    return try {
        // Try Mistral-Nemo first (current model)
        OpenRouterModels.MistralNemo
    } catch (e: Exception) {
        logger.warn { "Mistral-Nemo not available, falling back to Claude-3-Sonnet" }
        OpenRouterModels.Claude3Sonnet
    }
}
```

### 4. Error Handling Strategy
Leverage Koog's built-in error handling:

- **Retries**: Koog automatically retries failed requests
- **Fallbacks**: Multiple model options if primary fails
- **Timeouts**: Configurable timeouts per provider
- **Rate limiting**: Koog handles OpenRouter rate limits

### 5. Migration Path
1. **Phase 1**: Add Koog dependency, keep existing LLMClassifier
2. **Phase 2**: Implement KoogLLMClassifier alongside existing
3. **Phase 3**: Replace usage in DiscordBot
4. **Phase 4**: Remove old LLMClassifier, update tests
5. **Phase 5**: Update configuration and documentation

## Interface Compatibility

### MessageClassification Preservation
Keep existing MessageClassification data class unchanged:

```kotlin
data class MessageClassification(
    val verdict: ScamVerdict,
    val prompt: String,
    val rawResponse: String,
    val modelName: String,
    val latencyMs: Long
)
```

### Method Signature Compatibility
Maintain same public interface:

```kotlin
// Current interface
suspend fun classifyMessage(message: String): MessageClassification

// New implementation (same signature)
suspend fun classifyMessage(message: String): MessageClassification
```

## Benefits Analysis

### Code Reduction
- **Current**: ~200 lines of HTTP client code, JSON parsing, error handling
- **New**: ~50 lines of Koog integration code
- **Reduction**: 75% fewer lines to maintain

### Reliability Improvements
- **Retries**: Koog handles transient failures automatically
- **Circuit breaking**: Built-in failure detection and recovery
- **Timeout management**: Per-request timeout configuration
- **Error classification**: Structured error types and handling

### Feature Enablement
- **Streaming**: Ready for streaming responses if needed
- **Tools**: Easy to add tools for enhanced classification
- **Multi-model**: Simple switching between OpenRouter models
- **Monitoring**: Built-in metrics and tracing support

## Risk Assessment

### Low Risk
- **Interface stability**: MessageClassification interface unchanged
- **Backward compatibility**: Existing components work unchanged
- **Rollback**: Easy to revert if issues arise

### Medium Risk  
- **Model behavior**: Different model might give different classifications
- **Performance**: Koog overhead vs direct HTTP calls
- **Configuration**: New configuration format to learn

### Mitigations
- **A/B testing**: Run both implementations in parallel initially
- **Monitoring**: Compare classification accuracy between implementations
- **Gradual rollout**: Feature flag to switch between implementations
- **Documentation**: Clear migration guide and troubleshooting

## Testing Strategy

### Unit Tests
```kotlin
class KoogLLMClassifierTest {
    @Test
    fun `should classify SCAM message correctly`() {
        val classifier = KoogLLMClassifier()
        val result = classifier.classifyMessage("DM me for free crypto!")
        assertEquals(ScamVerdict.SCAM, result.verdict)
    }
    
    @Test
    fun `should handle model fallbacks`() {
        // Test fallback when Mistral-Nemo unavailable
    }
}
```

### Integration Tests
```kotlin
class DiscordBotIntegrationTest {
    @Test
    fun `should work with Koog classifier`() {
        // Test full DiscordBot flow with KoogLLMClassifier
    }
}
```

### Performance Tests
- **Latency**: Measure classification latency vs current implementation
- **Throughput**: Test concurrent message processing
- **Memory**: Monitor memory usage with Koog vs HTTP client