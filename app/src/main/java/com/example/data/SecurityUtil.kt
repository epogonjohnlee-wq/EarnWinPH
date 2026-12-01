package com.example.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecurityUtil {
    private val secureRandom = SecureRandom()
    private const val UPPER_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER_CHARS = "abcdefghijkmnopqrstuvwxyz"
    private const val DIGIT_CHARS = "0123456789"

    const val ADMIN_NAME = "Johnlee Epogon"
    const val ADMIN_PASSWORD = "AdminLee"

    private const val VAULT_KEY_ALIAS = "earnwinph_admin_vault_key"
    private const val GCM_TAG_BITS = 128

    @Volatile
    private var jvmFallbackKey: SecretKey? = null

    fun isAdminCredentials(name: String, password: String): Boolean {
        return name.trim().equals(ADMIN_NAME, ignoreCase = true) && password == ADMIN_PASSWORD
    }

    fun isReservedAdminName(name: String): Boolean {
        return name.trim().equals(ADMIN_NAME, ignoreCase = true)
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytesToHex(bytes)
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        val hashBytes = digest.digest(input)
        return bytesToHex(hashBytes)
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        val actual = hashPassword(password, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun getDeviceIpAddress(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val addresses = interfaces
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress }
            val ipv4 = addresses.firstOrNull { it is Inet4Address }?.hostAddress
            val ipv6 = addresses.firstOrNull { it is Inet6Address }?.hostAddress?.substringBefore('%')
            ipv4 ?: ipv6 ?: "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }

    fun encryptForAdminVault(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        return runCatching {
            val secretKey = getOrCreateVaultKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            "${bytesToHex(iv)}:${bytesToHex(cipherBytes)}"
        }.getOrDefault("")
    }

    fun decryptFromAdminVault(encoded: String): String? {
        if (encoded.isBlank() || !encoded.contains(':')) return null
        return runCatching {
            val parts = encoded.split(':', limit = 2)
            if (parts.size != 2) return null
            val iv = hexToBytes(parts[0])
            val cipherBytes = hexToBytes(parts[1])
            val secretKey = getOrCreateVaultKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun getOrCreateVaultKey(): SecretKey {
        return runCatching {
            val keyStore = KeyStore.getInstance("AndroidKeyStore")
            keyStore.load(null)
            val existing = keyStore.getKey(VAULT_KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                existing
            } else {
                val generator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    "AndroidKeyStore"
                )
                val spec = KeyGenParameterSpec.Builder(
                    VAULT_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                generator.init(spec)
                generator.generateKey()
            }
        }.getOrElse {
            // Pure-JVM unit test environment fallback (no AndroidKeyStore provider)
            jvmFallbackKey ?: synchronized(this) {
                jvmFallbackKey ?: KeyGenerator.getInstance("AES").apply {
                    init(256, secureRandom)
                }.generateKey().also { jvmFallbackKey = it }
            }
        }
    }

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        require(clean.length % 2 == 0) { "Invalid hex string" }
        return ByteArray(clean.length / 2) { index ->
            clean.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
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
