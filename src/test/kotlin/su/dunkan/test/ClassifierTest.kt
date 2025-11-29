package su.dunkan.test

import kotlinx.coroutines.runBlocking
import su.dunkan.llm.LLMClassifier
import su.dunkan.llm.KoogLLMClassifier

/**
 * Simple test to verify both classifiers work.
 */
fun main() = runBlocking {
    println("Testing LLM Classifiers...")
    
    val testMessage = "Click this link for free nitro: http://suspicious-link.com"
    
    try {
        println("\n1. Testing original LLMClassifier:")
        val originalClassifier = LLMClassifier()
        val result1 = originalClassifier.classifyMessage(testMessage)
        println("   Result: ${result1.verdict} (${result1.latencyMs}ms)")
        
    } catch (e: Exception) {
        println("   Error: ${e.message}")
    }
    
    try {
        println("\n2. Testing KoogLLMClassifier:")
        val koogClassifier = KoogLLMClassifier()
        val result2 = koogClassifier.classifyMessage(testMessage)
        println("   Result: ${result2.verdict} (${result2.latencyMs}ms)")
        
    } catch (e: Exception) {
        println("   Error: ${e.message}")
    }
    
    println("\nTest completed!")
}