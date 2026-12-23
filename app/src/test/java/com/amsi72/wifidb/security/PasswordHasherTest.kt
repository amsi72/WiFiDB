package com.amsi72.wifidb.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun `hash and verify succeeds for matching password`() {
        val record = PasswordHasher.hash("MinhaSenhaSegura#2026", iterations = 10_000)
        assertTrue(PasswordHasher.verify("MinhaSenhaSegura#2026", record))
        assertFalse(PasswordHasher.verify("SenhaErrada", record))
    }

    @Test
    fun `same password generates unique salts and hashes`() {
        val r1 = PasswordHasher.hash("123456", iterations = 10_000)
        val r2 = PasswordHasher.hash("123456", iterations = 10_000)
        assertNotEquals(r1.saltBase64, r2.saltBase64)
        assertNotEquals(r1.hashBase64, r2.hashBase64)
    }
}
