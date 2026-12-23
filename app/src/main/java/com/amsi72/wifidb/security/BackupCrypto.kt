package com.amsi72.wifidb.security

import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupCrypto {
    private const val KDF_ALG = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALG = "AES/GCM/NoPadding"
    private const val DEFAULT_ITERATIONS = 120_000
    private const val LEGACY_ITERATIONS = 65_536
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128

    fun encrypt(plainJson: String, password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
        val keySpec = deriveKey(password, salt, DEFAULT_ITERATIONS)

        val cipher = Cipher.getInstance(CIPHER_ALG)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(TAG_BITS, iv))
        val cipherText = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))

        return JSONObject().apply {
            put("version", 2)
            put("encrypted", true)
            put("alg", "AES-256-GCM")
            put("kdf", KDF_ALG)
            put("iterations", DEFAULT_ITERATIONS)
            put("salt", Base64.getEncoder().encodeToString(salt))
            put("iv", Base64.getEncoder().encodeToString(iv))
            put("data", Base64.getEncoder().encodeToString(cipherText))
        }.toString(2)
    }

    fun decrypt(envelope: JSONObject, password: String): String {
        val salt = Base64.getDecoder().decode(envelope.getString("salt"))
        val iv = Base64.getDecoder().decode(envelope.getString("iv"))
        val cipherText = Base64.getDecoder().decode(envelope.getString("data"))
        val iterations = envelope.optInt("iterations", LEGACY_ITERATIONS).coerceIn(10_000, 1_000_000)

        val keySpec = deriveKey(password, salt, iterations)
        val cipher = Cipher.getInstance(CIPHER_ALG)
        cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(TAG_BITS, iv))
        val plainBytes = cipher.doFinal(cipherText)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        return try {
            val keyBytes = SecretKeyFactory.getInstance(KDF_ALG).generateSecret(spec).encoded
            SecretKeySpec(keyBytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
