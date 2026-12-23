package com.amsi72.wifidb.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordHashRecord(
    val saltBase64: String,
    val hashBase64: String,
    val iterations: Int = DEFAULT_ITERATIONS
) {
    companion object {
        const val DEFAULT_ITERATIONS = 120_000
    }
}

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hash(password: String, iterations: Int = PasswordHashRecord.DEFAULT_ITERATIONS): PasswordHashRecord {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = derive(password.toCharArray(), salt, iterations)
        return PasswordHashRecord(
            saltBase64 = Base64.getEncoder().encodeToString(salt),
            hashBase64 = Base64.getEncoder().encodeToString(derived),
            iterations = iterations
        )
    }

    fun verify(password: String, record: PasswordHashRecord): Boolean {
        return try {
            val salt = Base64.getDecoder().decode(record.saltBase64)
            val expected = Base64.getDecoder().decode(record.hashBase64)
            val actual = derive(password.toCharArray(), salt, record.iterations)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun derive(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
