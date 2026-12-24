package com.amsi72.wifidb.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.amsi72.wifidb.security.BackupCrypto
import com.amsi72.wifidb.security.KeystoreCryptoManager
import com.amsi72.wifidb.security.PasswordHashRecord
import com.amsi72.wifidb.security.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AutoLockTimeout(val label: String, val millis: Long) {
    IMMEDIATE("Imediato ao sair", 0L),
    SECONDS_30("30 segundos", 30_000L),
    MINUTE_1("1 minuto", 60_000L),
    MINUTES_5("5 minutos", 300_000L);

    companion object {
        fun fromName(name: String?): AutoLockTimeout =
            entries.firstOrNull { it.name == name } ?: SECONDS_30
    }
}

sealed class BackupReadResult {
    data class PlainNetworks(val networks: List<WifiNetwork>) : BackupReadResult()
    data class EncryptedEnvelope(val envelope: JSONObject) : BackupReadResult()
}

class WifiVaultRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("wifidb_prefs", Context.MODE_PRIVATE)
    private val vaultFile = File(appContext.filesDir, "wifidb_vault.enc")
    private val ioMutex = Mutex()

    fun isPasswordConfigured(): Boolean {
        val hash = prefs.getString(KEY_PASS_HASH, null)
        val salt = prefs.getString(KEY_PASS_SALT, null)
        return !hash.isNullOrBlank() && !salt.isNullOrBlank()
    }

    fun saveMasterPassword(password: String) {
        val record = PasswordHasher.hash(password)
        prefs.edit()
            .putString(KEY_PASS_SALT, record.saltBase64)
            .putString(KEY_PASS_HASH, record.hashBase64)
            .putInt(KEY_PASS_ITER, record.iterations)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    fun getLockoutRemainingSeconds(): Long {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val remaining = until - System.currentTimeMillis()
        return if (remaining > 0) (remaining + 999L) / 1000L else 0L
    }

    fun verifyMasterPassword(password: String): Boolean {
        if (getLockoutRemainingSeconds() > 0L) return false
        val salt = prefs.getString(KEY_PASS_SALT, null) ?: return false
        val hash = prefs.getString(KEY_PASS_HASH, null) ?: return false
        val iter = prefs.getInt(KEY_PASS_ITER, PasswordHashRecord.DEFAULT_ITERATIONS)

        val ok = PasswordHasher.verify(password, PasswordHashRecord(salt, hash, iter))
        if (ok) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .apply()
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val lockoutMs = if (attempts >= 5) 30_000L * (attempts - 4).coerceAtMost(6) else 0L
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, attempts)
                .putLong(KEY_LOCKOUT_UNTIL, if (lockoutMs > 0) System.currentTimeMillis() + lockoutMs else 0L)
                .apply()
        }
        return ok
    }

    fun isDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, false)
    fun setDarkTheme(dark: Boolean) = prefs.edit().putBoolean(KEY_DARK_THEME, dark).apply()

    fun getThemeConfig(): com.amsi72.wifidb.ui.WifiThemeConfig {
        val defaultPreset = if (isDarkTheme()) {
            com.amsi72.wifidb.ui.WifiThemePreset.SATURNO_ORBITA
        } else {
            com.amsi72.wifidb.ui.WifiThemePreset.CLARO
        }
        val preset = com.amsi72.wifidb.ui.WifiThemePreset.fromName(
            prefs.getString(KEY_THEME_PRESET, defaultPreset.name)
        )
        return com.amsi72.wifidb.ui.WifiThemeConfig(
            preset = preset,
            backgroundHex = prefs.getLong(KEY_THEME_BG, preset.backgroundHex),
            surfaceHex = prefs.getLong(KEY_THEME_SURFACE, preset.surfaceHex),
            accentHex = prefs.getLong(KEY_THEME_ACCENT, preset.accentHex),
            lockHex = prefs.getLong(KEY_THEME_LOCK, preset.lockHex)
        )
    }

    fun setThemeConfig(config: com.amsi72.wifidb.ui.WifiThemeConfig) {
        prefs.edit()
            .putBoolean(KEY_DARK_THEME, config.isDark)
            .putString(KEY_THEME_PRESET, config.preset.name)
            .putLong(KEY_THEME_BG, config.backgroundHex)
            .putLong(KEY_THEME_SURFACE, config.surfaceHex)
            .putLong(KEY_THEME_ACCENT, config.accentHex)
            .putLong(KEY_THEME_LOCK, config.lockHex)
            .apply()
    }

    fun isFlagSecureEnabled(): Boolean = prefs.getBoolean(KEY_FLAG_SECURE, true)
    fun setFlagSecureEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_FLAG_SECURE, enabled).apply()

    fun isAutoCheckUpdatesEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true)
    fun setAutoCheckUpdatesEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATES, enabled).apply()

    fun getAutoLockTimeout(): AutoLockTimeout =
        AutoLockTimeout.fromName(prefs.getString(KEY_AUTO_LOCK, AutoLockTimeout.SECONDS_30.name))

    fun setAutoLockTimeout(timeout: AutoLockTimeout) =
        prefs.edit().putString(KEY_AUTO_LOCK, timeout.name).apply()

    suspend fun loadNetworks(): List<WifiNetwork> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            if (!vaultFile.exists()) return@withLock emptyList()
            val encrypted = vaultFile.readBytes()
            if (encrypted.isEmpty()) return@withLock emptyList()
            val json = KeystoreCryptoManager.decrypt(encrypted)
            parseNetworksJson(JSONArray(json))
        }
    }

    suspend fun saveNetworks(networks: List<WifiNetwork>) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val json = toJsonArray(networks).toString()
            val encrypted = KeystoreCryptoManager.encrypt(json)
            val tempFile = File(appContext.filesDir, "wifidb_vault.tmp")
            tempFile.writeBytes(encrypted)
            if (!tempFile.renameTo(vaultFile)) {
                vaultFile.writeBytes(encrypted)
                tempFile.delete()
            }
        }
    }

    suspend fun exportToUri(uri: Uri, format: String, networks: List<WifiNetwork>) = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        when (format.lowercase(Locale.ROOT)) {
            "pdf" -> {
                val pdf = PdfDocument()
                val pageWidth = 595
                val pageHeight = 842
                val margin = 40f
                val contentWidth = (pageWidth - margin * 2).toInt()

                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(21, 101, 192)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 18f
                }
                val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(90, 100, 115)
                    textSize = 11f
                }
                val ssidPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(25, 32, 43)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 13f
                }
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(45, 55, 72)
                    textSize = 12f
                }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(220, 225, 232)
                    strokeWidth = 1f
                }

                var pageNumber = 1
                var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                var canvas = page.canvas
                var y = 48f

                canvas.drawText("WiFiDB — Redes Wi-Fi", margin, y, titlePaint)
                y += 20f
                val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ROOT).format(Date())
                canvas.drawText("Total: ${networks.size} redes  •  Gerado em $dateStr", margin, y, subPaint)
                y += 14f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 18f

                networks.forEachIndexed { index, net ->
                    val ssidLayout = StaticLayout.Builder
                        .obtain("${index + 1}. ${net.ssid}", 0, "${index + 1}. ${net.ssid}".length, ssidPaint, contentWidth)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .build()

                    val passText = if (net.password.isEmpty()) "(sem senha)" else net.password
                    val details = buildString {
                        append("Segurança: ${net.security.label}  •  Senha: $passText")
                        if (net.hidden) append("  [Oculta]")
                        if (net.notes.isNotBlank()) append("\nObs: ${net.notes}")
                    }
                    val bodyLayout = StaticLayout.Builder
                        .obtain(details, 0, details.length, bodyPaint, contentWidth - 14)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .build()

                    val blockHeight = ssidLayout.height + bodyLayout.height + 20f
                    if (y + blockHeight > pageHeight - 48f) {
                        pdf.finishPage(page)
                        pageNumber++
                        page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                        canvas = page.canvas
                        y = 48f
                    }

                    canvas.save()
                    canvas.translate(margin, y)
                    ssidLayout.draw(canvas)
                    canvas.restore()
                    y += ssidLayout.height + 4f

                    canvas.save()
                    canvas.translate(margin + 14f, y)
                    bodyLayout.draw(canvas)
                    canvas.restore()
                    y += bodyLayout.height + 8f

                    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                    y += 12f
                }

                pdf.finishPage(page)
                resolver.openOutputStream(uri)?.use { out ->
                    pdf.writeTo(out)
                } ?: error("Não foi possível abrir o arquivo de destino.")
                pdf.close()
            }

            "txt" -> {
                val content = buildString {
                    appendLine("========================================")
                    appendLine("         WiFiDB — REDES WI-FI")
                    appendLine("========================================")
                    appendLine("Total de redes: ${networks.size}")
                    appendLine()
                    networks.forEachIndexed { index, net ->
                        appendLine("${index + 1}. Rede (SSID): ${net.ssid}")
                        appendLine("   Segurança:   ${net.security.label}")
                        appendLine("   Senha:       ${net.password.ifEmpty { "(sem senha)" }}")
                        if (net.hidden) appendLine("   Oculta:      Sim")
                        if (net.notes.isNotBlank()) appendLine("   Notas:       ${net.notes}")
                        appendLine("----------------------------------------")
                    }
                }
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(StandardCharsets.UTF_8))
                } ?: error("Não foi possível abrir o arquivo de destino.")
            }

            else -> {
                val json = toJsonArray(networks).toString(2)
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(StandardCharsets.UTF_8))
                } ?: error("Não foi possível abrir o arquivo de destino.")
            }
        }
    }

    suspend fun writeBackupToUri(uri: Uri, password: String?, networks: List<WifiNetwork>) = withContext(Dispatchers.IO) {
        val plainJson = toJsonArray(networks).toString(2)
        val output = if (!password.isNullOrBlank()) {
            BackupCrypto.encrypt(plainJson, password)
        } else {
            plainJson
        }
        appContext.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(output.toByteArray(StandardCharsets.UTF_8))
        } ?: error("Não foi possível gravar o backup.")
    }

    suspend fun readBackupFromUri(uri: Uri): BackupReadResult = withContext(Dispatchers.IO) {
        val content = appContext.contentResolver.openInputStream(uri)?.bufferedReader(StandardCharsets.UTF_8)?.use {
            it.readText().trim()
        } ?: error("Não foi possível ler o arquivo.")

        require(content.isNotEmpty()) { "O arquivo selecionado está vazio." }
        if (content.startsWith("{")) {
            val obj = JSONObject(content)
            if (obj.optBoolean("encrypted", false)) {
                return@withContext BackupReadResult.EncryptedEnvelope(obj)
            }
        }
        BackupReadResult.PlainNetworks(parseNetworksJson(JSONArray(content)))
    }

    suspend fun decryptBackupEnvelope(envelope: JSONObject, password: String): List<WifiNetwork> =
        withContext(Dispatchers.Default) {
            val plain = BackupCrypto.decrypt(envelope, password)
            parseNetworksJson(JSONArray(plain))
        }

    fun toJsonArray(networks: List<WifiNetwork>): JSONArray {
        val array = JSONArray()
        for (net in networks) {
            array.put(JSONObject().apply {
                put("id", net.id)
                put("ssid", net.ssid)
                put("security", net.security.name)
                put("password", net.password)
                if (net.hidden) put("hidden", true)
                if (net.notes.isNotBlank()) put("notes", net.notes)
                put("updatedAt", net.updatedAt)
            })
        }
        return array
    }

    fun parseNetworksJson(array: JSONArray): List<WifiNetwork> {
        val result = ArrayList<WifiNetwork>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val ssid = obj.optString("ssid", "").trim()
            if (ssid.isEmpty()) continue
            val pass = obj.optString("password", "")
            val secArray = obj.optJSONArray("security")
            val rawSec = if (secArray != null && secArray.length() > 0) {
                secArray.optString(0, "")
            } else {
                obj.optString("security", "")
            }
            val security = WifiSecurity.entries.firstOrNull { it.name == rawSec }
                ?: WifiSecurity.fromRaw(rawSec, hasPassword = pass.isNotEmpty())

            result.add(
                WifiNetwork(
                    id = obj.optString("id", "").ifBlank { java.util.UUID.randomUUID().toString() },
                    ssid = ssid,
                    security = security,
                    password = if (security == WifiSecurity.OPEN) "" else pass,
                    hidden = obj.optBoolean("hidden", false),
                    notes = obj.optString("notes", ""),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return result
    }

    companion object {
        private const val KEY_PASS_SALT = "master_pass_salt"
        private const val KEY_PASS_HASH = "master_pass_hash"
        private const val KEY_PASS_ITER = "master_pass_iter"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_FLAG_SECURE = "flag_secure"
        private const val KEY_AUTO_LOCK = "auto_lock_timeout"
        private const val KEY_AUTO_CHECK_UPDATES = "auto_check_updates"
        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_THEME_BG = "theme_bg"
        private const val KEY_THEME_SURFACE = "theme_surface"
        private const val KEY_THEME_ACCENT = "theme_accent"
        private const val KEY_THEME_LOCK = "theme_lock"
    }
}
