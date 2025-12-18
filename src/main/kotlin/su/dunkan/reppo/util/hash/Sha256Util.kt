package su.dunkan.reppo.util.hash

import java.security.MessageDigest

/**
 * Utility class for SHA-256 hashing operations.
 */
object Sha256Util {
    /**
     * Computes the SHA-256 hash of the input string and returns it as a hexadecimal string.
     *
     * @param input The input string to hash
     * @return The SHA-256 hash as a hexadecimal string
     */
    fun hash(input: String): String {
        val bytes = input.toByteArray()
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}