package com.infinityfe.app.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.crypto.KeyGenerator

class CredentialVaultAndNetworkPolicyTest {

    private fun generateTestCipher(): AesGcmSecretCipher {
        val generator = KeyGenerator.getInstance("AES")
        generator.init(256)
        val key = generator.generateKey()
        return AesGcmSecretCipher { key }
    }

    private fun locateResXml(name: String): File {
        val candidates = listOf(
            File("src/main/res/xml/$name"),
            File("app/src/main/res/xml/$name")
        )
        return candidates.firstOrNull { it.exists() } ?: candidates.first()
    }

    @Test
    fun `AesGcmSecretCipher encrypts with enc_v1 prefix, uses random IV, and decrypts cleanly`() {
        val cipher = generateTestCipher()
        val secret = "super-secret-ra-api-key-987654"

        val c1 = cipher.encrypt(secret)
        val c2 = cipher.encrypt(secret)

        assertTrue(c1.startsWith(AesGcmSecretCipher.ENCRYPTED_PREFIX))
        assertTrue(c2.startsWith(AesGcmSecretCipher.ENCRYPTED_PREFIX))
        assertFalse(c1.contains(secret))
        assertNotEquals(c1, c2)
        assertEquals(secret, cipher.decrypt(c1))
        assertEquals(secret, cipher.decrypt(c2))
        assertEquals(c1, cipher.encrypt(c1))
        assertEquals("", cipher.encrypt(""))
        assertEquals("", cipher.decrypt(""))
    }

    @Test
    fun `AesGcmSecretCipher passes through legacy plaintext and handles wrong key safely`() {
        val cipherA = generateTestCipher()
        val cipherB = generateTestCipher()

        assertEquals("legacy_plain_token", cipherA.decrypt("legacy_plain_token"))

        val encryptedWithA = cipherA.encrypt("romm-password")
        assertEquals("", cipherB.decrypt(encryptedWithA))
        assertEquals("", cipherA.decrypt("enc:v1:not-valid-base64!!!"))
    }

    @Test
    fun `NetworkPolicy distinguishes LAN RomM URLs from public cleartext URLs`() {
        assertTrue(NetworkPolicy.isPrivateOrLocalHost("http://192.168.1.50:3000"))
        assertTrue(NetworkPolicy.isPrivateOrLocalHost("http://10.0.0.15:8080"))
        assertTrue(NetworkPolicy.isPrivateOrLocalHost("http://172.16.0.10"))
        assertTrue(NetworkPolicy.isPrivateOrLocalHost("http://172.31.255.254"))
        assertTrue(NetworkPolicy.isPrivateOrLocalHost("http://127.0.0.1:8000"))
        assertTrue(NetworkPolicy.isPrivateOrLocalHost("http://localhost:3000"))
        assertTrue(NetworkPolicy.isPrivateOrLocalHost("http://romm.local"))
        assertTrue(NetworkPolicy.isPrivateOrLocalHost("http://nas:3000"))

        assertFalse(NetworkPolicy.isPrivateOrLocalHost("http://172.15.0.1"))
        assertFalse(NetworkPolicy.isPrivateOrLocalHost("http://172.32.0.1"))
        assertFalse(NetworkPolicy.isPrivateOrLocalHost("https://retroachievements.org"))

        assertFalse(NetworkPolicy.isCleartextPublicUrl("http://192.168.1.50:3000"))
        assertFalse(NetworkPolicy.isCleartextPublicUrl("https://romm.example.com"))
        assertTrue(NetworkPolicy.isCleartextPublicUrl("http://romm.example.com"))
        assertTrue(NetworkPolicy.isEnforcedHttpsDomain("https://thumbnails.libretro.com/Nintendo"))
    }

    @Test
    fun `network security config and backup exclusion XMLs declare expected rules`() {
        val netXml = locateResXml("network_security_config.xml").readText()
        assertTrue(netXml.contains("""<base-config cleartextTrafficPermitted="true">"""))
        assertTrue(netXml.contains("""<domain-config cleartextTrafficPermitted="false">"""))
        NetworkPolicy.ENFORCED_HTTPS_DOMAINS.forEach { domain ->
            assertTrue("Missing HTTPS-enforced domain $domain", netXml.contains(domain))
        }

        val backupXml = locateResXml("backup_rules.xml").readText()
        assertTrue(backupXml.contains("datastore/infinity_credentials.preferences_pb"))
        assertTrue(backupXml.contains("diagnostics/"))

        val extractionXml = locateResXml("data_extraction_rules.xml").readText()
        assertTrue(extractionXml.contains("datastore/infinity_credentials.preferences_pb"))
        assertTrue(extractionXml.contains("diagnostics/"))
    }
}
