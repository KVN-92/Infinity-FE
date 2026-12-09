package com.infinityfe.app.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SecretCipher {
    fun encrypt(plaintext: String): String
    fun decrypt(stored: String): String
}

class AesGcmSecretCipher(
    private val secretKeyProvider: () -> SecretKey
) : SecretCipher {

    private val random = SecureRandom()

    override fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        if (plaintext.startsWith(ENCRYPTED_PREFIX)) return plaintext
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val key = secretKeyProvider()
        val iv = try {
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher.iv?.takeIf { it.size == GCM_IV_BYTES }
                ?: ByteArray(GCM_IV_BYTES).also { generated ->
                    random.nextBytes(generated)
                    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, generated))
                }
        } catch (_: Exception) {
            ByteArray(GCM_IV_BYTES).also { generated ->
                random.nextBytes(generated)
                cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, generated))
            }
        }
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val payload = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, payload, 0, iv.size)
        System.arraycopy(ciphertext, 0, payload, iv.size, ciphertext.size)
        val encoded = Base64.getEncoder().withoutPadding().encodeToString(payload)
        return "$ENCRYPTED_PREFIX$encoded"
    }

    override fun decrypt(stored: String): String {
        if (stored.isEmpty()) return ""
        if (!stored.startsWith(ENCRYPTED_PREFIX)) {
            // Transparent legacy plaintext passthrough until migrated.
            return stored
        }
        return runCatching {
            val encoded = stored.removePrefix(ENCRYPTED_PREFIX)
            val payload = Base64.getDecoder().decode(encoded)
            if (payload.size <= GCM_IV_BYTES) return@runCatching ""
            val iv = payload.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = payload.copyOfRange(GCM_IV_BYTES, payload.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKeyProvider(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    companion object {
        const val ENCRYPTED_PREFIX = "enc:v1:"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128

        fun isEncryptedValue(value: String): Boolean = value.startsWith(ENCRYPTED_PREFIX)
    }
}

class AndroidKeystoreSecretCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : SecretCipher {

    private val delegate = AesGcmSecretCipher(::getOrCreateKey)

    override fun encrypt(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        return runCatching { delegate.encrypt(plaintext) }.getOrElse {
            runCatching { deleteKey() }
            runCatching { delegate.encrypt(plaintext) }.getOrDefault("")
        }
    }

    override fun decrypt(stored: String): String = delegate.decrypt(stored)

    @Synchronized
    private fun deleteKey() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(keyAlias)) {
            keyStore.deleteEntry(keyAlias)
        }
    }

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "infinity_fe_credentials_aes_v1"
    }
}

object NetworkPolicy {
    val ENFORCED_HTTPS_DOMAINS: Set<String> = setOf(
        "retroachievements.org",
        "steamgriddb.com",
        "screenscraper.fr",
        "libretro.com",
        "github.com"
    )

    fun extractHost(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
        val host = runCatching { URI(withScheme).host }.getOrNull().orEmpty()
        return host.trim('[', ']').lowercase(Locale.US)
    }

    fun isPrivateOrLocalHost(rawUrl: String): Boolean {
        val host = extractHost(rawUrl)
        if (host.isEmpty()) return false
        if (host == "localhost" || host == "::1" || host == "0:0:0:0:0:0:0:1") return true
        if (host.endsWith(".local") ||
            host.endsWith(".lan") ||
            host.endsWith(".home") ||
            host.endsWith(".internal") ||
            host.endsWith(".localdomain")
        ) {
            return true
        }
        val ipv4 = parseIpv4(host)
        if (ipv4 != null) {
            val (a, b, _, _) = ipv4
            return when {
                a == 127 -> true
                a == 10 -> true
                a == 192 && b == 168 -> true
                a == 172 && b in 16..31 -> true
                a == 100 && b in 64..127 -> true // Tailscale / CGNAT
                a == 169 && b == 254 -> true // Link-local
                a == 0 -> true
                else -> false
            }
        }
        // Unqualified single-label hostname (e.g. "romm", "nas") on a LAN.
        if (!host.contains('.') && !host.contains(':')) return true
        return false
    }

    fun isCleartextPublicUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase(Locale.US)
        if (!lower.startsWith("http://")) return false
        val host = extractHost(trimmed)
        if (host.isEmpty()) return false
        return !isPrivateOrLocalHost(trimmed)
    }

    fun isEnforcedHttpsDomain(hostOrUrl: String): Boolean {
        val host = extractHost(hostOrUrl)
        if (host.isEmpty()) return false
        return ENFORCED_HTTPS_DOMAINS.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    private fun parseIpv4(host: String): IntArray? {
        val parts = host.split('.')
        if (parts.size != 4) return null
        val octets = IntArray(4)
        for (i in 0 until 4) {
            val value = parts[i].toIntOrNull() ?: return null
            if (value !in 0..255) return null
            octets[i] = value
        }
        return octets
    }
}
