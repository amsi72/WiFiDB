package com.amsi72.wifidb.data

object WifiQrParser {

    fun parse(content: String?): WifiNetwork? {
        if (content.isNullOrBlank()) return null
        val trimmed = content.trim()
        if (!trimmed.startsWith("WIFI:", ignoreCase = true)) return null

        val payload = trimmed.substring(5)
        var ssid = ""
        var password = ""
        var typeRaw = ""
        var hidden = false

        var idx = 0
        val len = payload.length
        while (idx < len) {
            if (payload[idx] == ';') {
                idx++
                continue
            }
            val colon = payload.indexOf(':', idx)
            if (colon < 0) break

            val key = payload.substring(idx, colon).trim().uppercase()
            val valueBuilder = StringBuilder()
            var cursor = colon + 1
            while (cursor < len) {
                val ch = payload[cursor]
                if (ch == '\\' && cursor + 1 < len) {
                    valueBuilder.append(payload[cursor + 1])
                    cursor += 2
                } else if (ch == ';') {
                    break
                } else {
                    valueBuilder.append(ch)
                    cursor++
                }
            }
            val value = valueBuilder.toString()
            when (key) {
                "S" -> ssid = value.trim()
                "P" -> password = value
                "T" -> typeRaw = value.trim()
                "H" -> hidden = value.trim().equals("true", ignoreCase = true) || value.trim() == "1"
            }
            idx = cursor + 1
        }

        if (ssid.isEmpty()) return null
        val security = WifiSecurity.fromRaw(typeRaw, hasPassword = password.isNotEmpty())
        val effectivePassword = if (security == WifiSecurity.OPEN) "" else password
        return WifiNetwork(
            ssid = ssid,
            security = security,
            password = effectivePassword,
            hidden = hidden
        )
    }

    fun toQrPayload(network: WifiNetwork): String {
        val type = if (network.password.isEmpty() || network.security == WifiSecurity.OPEN) {
            "nopass"
        } else {
            network.security.qrType
        }
        val hiddenPart = if (network.hidden) "H:true;" else ""
        return "WIFI:T:$type;S:${escape(network.ssid)};P:${escape(network.password)};$hiddenPart;"
    }

    fun escape(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
            .replace("\"", "\\\"")
    }
}
