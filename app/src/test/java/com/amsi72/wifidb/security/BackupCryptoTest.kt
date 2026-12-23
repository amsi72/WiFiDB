package com.amsi72.wifidb.security

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {

    @Test
    fun `encrypt and decrypt round trip succeeds`() {
        val sampleJson = """[{"ssid":"RedeTeste","security":"WPA_WPA2","password":"abc12345"}]"""
        val encryptedStr = BackupCrypto.encrypt(sampleJson, "BackupPass!99")
        val envelope = JSONObject(encryptedStr)
        assertTrue(envelope.getBoolean("encrypted"))
        assertEquals("AES-256-GCM", envelope.getString("alg"))

        val decrypted = BackupCrypto.decrypt(envelope, "BackupPass!99")
        assertEquals(sampleJson, decrypted)
    }

    @Test(expected = Exception::class)
    fun `decrypt with wrong password throws exception`() {
        val encryptedStr = BackupCrypto.encrypt("""[{"ssid":"A"}]""", "correct-pass")
        BackupCrypto.decrypt(JSONObject(encryptedStr), "wrong-pass")
    }
}
