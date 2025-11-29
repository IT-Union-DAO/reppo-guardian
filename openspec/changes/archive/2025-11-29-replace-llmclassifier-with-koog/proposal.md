# Replace LLMClassifier with Koog AIAgent Interface

## Summary
Replace the current custom HTTP-based LLMClassifier implementation with Koog library's AIAgent interface to leverage OpenRouter integration using idiomatic Kotlin patterns and gain access to advanced AI agent capabilities.

## Motivation
The current LLMClassifier implementation uses direct HTTP calls to OpenRouter API, which requires manual error handling, request formatting, and response parsing. By migrating to Koog's AIAgent interface, we can:

- **Simplify code**: Remove manual HTTP client management and JSON parsing
- **Improve reliability**: Leverage Koog's built-in retry logic and error handling
- **Gain capabilities**: Access to advanced agent features like tools, streaming, and strategies
- **Better integration**: Seamless Ktor plugin integration with centralized configuration
- **Future-proof**: Easy to extend with additional LLM providers or agent strategies

## Scope
Replace the custom LLMClassifier with Koog-based implementation while maintaining the existing MessageClassification interface and ScamVerdict enum to ensure compatibility with existing DiscordBot, ShadowCopyManager, and JsonlLogger components.

## Technical Approach
1. Add Koog Ktor plugin dependency to build.gradle.kts
2. Configure OpenRouter provider in application.yaml using Koog's configuration format
3. Replace LLMClassifier class with Koog AIAgent wrapper
4. Maintain MessageClassification data class for backward compatibility
5. Use simpleOpenRouterExecutor with Mistral-Nemo model (or closest available)
6. Preserve existing system prompt and classification logic
7. Update latency measurement using Koog's built-in timing

## Benefits
- **Reduced complexity**: ~200 lines of custom HTTP code replaced with ~50 lines of Koog integration
- **Better error handling**: Koog provides robust retry logic and error recovery
- **Enhanced capabilities**: Access to streaming, tools, and agent strategies if needed later
- **Configuration management**: Centralized OpenRouter configuration via application.yaml
- **Testing**: Easier unit testing with Koog's test utilities
- **Maintenance**: Less code to maintain, fewer dependencies to manage

## Risks and Mitigations
- **Model availability**: Mistral-Nemo might not be available in Koog's OpenRouterModels
  - *Mitigation*: Use closest available model (Claude/GPT) and document the change
- **API compatibility**: Koog's response format might differ from current implementation
  - *Mitigation*: Create adapter layer to maintain MessageClassification interface
- **Dependency changes**: Adding Koog dependency affects build
  - *Mitigation*: Koog is well-maintained and compatible with existing stack

## Why
The current LLMClassifier implementation uses direct HTTP calls to OpenRouter API, which requires manual error handling, request formatting, and response parsing. This creates maintenance overhead and limits our ability to leverage advanced AI agent capabilities. By migrating to Koog's AIAgent interface, we can:

- **Reduce complexity**: Eliminate ~200 lines of custom HTTP code in favor of Koog's ~50 lines of integration
- **Improve reliability**: Leverage Koog's built-in retry logic, error handling, and circuit breaking
- **Enable advanced features**: Gain access to streaming responses, tool integration, and agent strategies
- **Centralize configuration**: Use Koog's standardized YAML configuration instead of custom environment variable handling
- **Future-proof**: Easily extend with additional LLM providers or agent capabilities without code changes

The migration maintains full backward compatibility by preserving the MessageClassification interface and ScamVerdict enum, ensuring DiscordBot, JsonlLogger, and other components continue to work without modification.

## Success Criteria
- [ ] Build succeeds with Koog dependency
- [ ] LLMClassifier replaced with Koog AIAgent wrapper
- [ ] OpenRouter integration works with existing environment variables
- [ ] Message classification returns SCAM/SAFE/UNSURE as before
- [ ] Latency measurement preserved
- [ ] All existing tests pass
- [ ] Discord bot functions correctly with new implementation