## 1. Project Setup and Dependencies
- [ ] 1.1 Add Koog Ktor plugin dependency to build.gradle.kts
- [ ] 1.2 Update gradle/libs.versions.toml with Koog version
- [ ] 1.3 Configure OpenRouter provider in application.yaml using Koog format
- [ ] 1.4 Verify build succeeds with new dependencies
- [ ] 1.5 Test Koog plugin installation and configuration

## 2. Koog LLM Classifier Implementation
- [ ] 2.1 Create KoogLLMClassifier class with AIAgent interface
- [ ] 2.2 Implement model selection logic (Mistral-Nemo → Claude-3-Sonnet → GPT-4o)
- [ ] 2.3 Preserve system prompt from README.md specification
- [ ] 2.4 Implement verdict parsing logic (SCAM/SAFE/UNSURE)
- [ ] 2.5 Add latency measurement using measureTimeMillis
- [ ] 2.6 Maintain MessageClassification return type for compatibility

## 3. Error Handling and Reliability
- [ ] 3.1 Implement retry logic using Koog's built-in capabilities
- [ ] 3.2 Add model fallback behavior when primary model unavailable
- [ ] 3.3 Configure timeout and rate limit handling
- [ ] 3.4 Add comprehensive error logging and monitoring
- [ ] 3.5 Test error scenarios and recovery paths

## 4. Integration and Compatibility
- [ ] 4.1 Update DiscordBot to use new KoogLLMClassifier
- [ ] 4.2 Verify JsonlLogger compatibility with new implementation
- [ ] 4.3 Ensure ShadowCopyManager works unchanged
- [ ] 4.4 Test VerificationManager integration
- [ ] 4.5 Maintain existing MessageClassification interface

## 5. Configuration Management
- [ ] 5.1 Update application.yaml with Koog configuration structure
- [ ] 5.2 Migrate environment variable usage to Koog format
- [ ] 5.3 Add fallback model configuration options
- [ ] 5.4 Document configuration changes in README.md
- [ ] 5.5 Test configuration loading and validation

## 6. Testing and Validation
- [ ] 6.1 Write unit tests for KoogLLMClassifier
- [ ] 6.2 Create integration tests for DiscordBot with new classifier
- [ ] 6.3 Test model selection and fallback behavior
- [ ] 6.4 Verify classification accuracy matches current implementation
- [ ] 6.5 Performance test latency and throughput
- [ ] 6.6 Test error handling and recovery scenarios

## 7. Build and Deployment
- [ ] 7.1 Ensure Gradle build completes successfully
- [ ] 7.2 Run full test suite and verify all pass
- [ ] 7.3 Test Discord bot functionality with new implementation
- [ ] 7.4 Validate OpenRouter API integration
- [ ] 7.5 Update deployment documentation if needed

## 8. Documentation and Cleanup
- [ ] 8.1 Update README.md with Koog integration details
- [ ] 8.2 Document model selection and fallback behavior
- [ ] 8.3 Add troubleshooting guide for Koog-related issues
- [ ] 8.4 Remove old LLMClassifier implementation
- [ ] 8.5 Update API documentation and examples

## 9. Quality Assurance
- [ ] 9.1 Code review new KoogLLMClassifier implementation
- [ ] 9.2 Verify no regression in existing functionality
- [ ] 9.3 Test with real Discord messages
- [ ] 9.4 Validate logging and monitoring output
- [ ] 9.5 Ensure backward compatibility for all components