package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtil {
    private val secureRandom = SecureRandom()
    private const val UPPER_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER_CHARS = "abcdefghijkmnopqrstuvwxyz"
    private const val DIGIT_CHARS = "0123456789"

    const val ADMIN_NAME = "Johnlee Epogon"
    const val ADMIN_PASSWORD = "AdminLee"

    fun isAdminCredentials(name: String, password: String): Boolean {
        return name.trim().equals(ADMIN_NAME, ignoreCase = true) && password == ADMIN_PASSWORD
    }

    fun isReservedAdminName(name: String): Boolean {
        return name.trim().equals(ADMIN_NAME, ignoreCase = true)
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        val hashBytes = digest.digest(input)
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        val actual = hashPassword(password, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    /** Generates random mixed-case + 5-digit referral code like AbC01765 */
    fun generateReferralCode(): String {
        val c1 = UPPER_CHARS[secureRandom.nextInt(UPPER_CHARS.length)]
        val c2 = LOWER_CHARS[secureRandom.nextInt(LOWER_CHARS.length)]
        val c3 = UPPER_CHARS[secureRandom.nextInt(UPPER_CHARS.length)]
        val digits = buildString {
            repeat(5) {
                append(DIGIT_CHARS[secureRandom.nextInt(DIGIT_CHARS.length)])
            }
        }
        return "$c1$c2$c3$digits"
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}
