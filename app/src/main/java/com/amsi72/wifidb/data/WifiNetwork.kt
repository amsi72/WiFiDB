package com.amsi72.wifidb.data

import java.util.UUID

enum class WifiSecurity(val label: String, val qrType: String) {
    WPA_WPA2("WPA/WPA2", "WPA"),
    WPA3("WPA3 (SAE)", "SAE"),
    WEP("WEP", "WEP"),
    OPEN("Aberta (sem senha)", "nopass");

    companion object {
        fun fromRaw(raw: String?, hasPassword: Boolean): WifiSecurity {
            val normalized = raw?.trim()?.uppercase() ?: ""
            return when {
                normalized.contains("WPA3") || normalized == "SAE" -> WPA3
                normalized.contains("WEP") -> WEP
                normalized == "NOPASS" || normalized == "OPEN" || normalized == "NONE" || !hasPassword -> OPEN
                else -> WPA_WPA2
            }
        }
    }
}

data class WifiNetwork(
    val id: String = UUID.randomUUID().toString(),
    val ssid: String,
    val security: WifiSecurity = WifiSecurity.WPA_WPA2,
    val password: String = "",
    val hidden: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
