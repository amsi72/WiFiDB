package com.amsi72.wifidb.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiQrParserTest {

    @Test
    fun `parse standard WPA QR payload`() {
        val parsed = WifiQrParser.parse("WIFI:T:WPA;S:MinhaRede;P:Senh@123;;")
        assertNotNull(parsed)
        assertEquals("MinhaRede", parsed!!.ssid)
        assertEquals("Senh@123", parsed.password)
        assertEquals(WifiSecurity.WPA_WPA2, parsed.security)
        assertFalse(parsed.hidden)
    }

    @Test
    fun `parse escaped special characters and hidden flag`() {
        val parsed = WifiQrParser.parse("""WIFI:T:SAE;S:Casa\:Sala\;5G;P:a\;b\\c\,d;H:true;;""")
        assertNotNull(parsed)
        assertEquals("Casa:Sala;5G", parsed!!.ssid)
        assertEquals("""a;b\c,d""", parsed.password)
        assertEquals(WifiSecurity.WPA3, parsed.security)
        assertTrue(parsed.hidden)
    }

    @Test
    fun `parse open network clears password`() {
        val parsed = WifiQrParser.parse("WIFI:T:nopass;S:CafeFree;P:ignored;;")
        assertNotNull(parsed)
        assertEquals(WifiSecurity.OPEN, parsed!!.security)
        assertEquals("", parsed.password)
    }

    @Test
    fun `invalid QR returns null`() {
        assertNull(WifiQrParser.parse("https://example.com"))
        assertNull(WifiQrParser.parse("WIFI:T:WPA;S:;P:1234;;"))
        assertNull(WifiQrParser.parse(null))
    }

    @Test
    fun `round trip payload preserves fields`() {
        val original = WifiNetwork(
            ssid = "Office:Main;2",
            security = WifiSecurity.WPA3,
            password = "pass\\word,123",
            hidden = true
        )
        val qr = WifiQrParser.toQrPayload(original)
        val decoded = WifiQrParser.parse(qr)
        assertNotNull(decoded)
        assertEquals(original.ssid, decoded!!.ssid)
        assertEquals(original.password, decoded.password)
        assertEquals(original.security, decoded.security)
        assertEquals(original.hidden, decoded.hidden)
    }
}
