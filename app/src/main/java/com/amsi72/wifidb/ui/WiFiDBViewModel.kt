package com.amsi72.wifidb.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.amsi72.wifidb.data.AutoLockTimeout
import com.amsi72.wifidb.data.BackupReadResult
import com.amsi72.wifidb.data.WifiNetwork
import com.amsi72.wifidb.data.WifiQrParser
import com.amsi72.wifidb.data.WifiSecurity
import com.amsi72.wifidb.data.WifiVaultRepository
import com.amsi72.wifidb.qr.QrBitmapHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class NearbyWifiNetwork(
    val ssid: String,
    val levelDbm: Int,
    val security: WifiSecurity,
    val isSaved: Boolean = false
)

data class WiFiDBUiState(
    val isPasswordConfigured: Boolean = false,
    val isUnlocked: Boolean = false,
    val darkTheme: Boolean = false,
    val themeConfig: WifiThemeConfig = WifiThemeConfig.fromPreset(WifiThemePreset.CLARO),
    val flagSecure: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.SECONDS_30,
    val networks: List<WifiNetwork> = emptyList(),
    val nearbyNetworks: List<NearbyWifiNetwork> = emptyList(),
    val isScanningWifi: Boolean = false,
    val hasScannedWifi: Boolean = false,
    val searchQuery: String = "",
    val selectedNetwork: WifiNetwork? = null,
    val scannedNetworkPendingConfirm: WifiNetwork? = null,
    val duplicateCandidate: WifiNetwork? = null,
    val pendingEncryptedBackup: JSONObject? = null,
    val pendingImportedNetworks: List<WifiNetwork>? = null,
    val isBusy: Boolean = false,
    val statusMessage: String? = null
)

class WiFiDBViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = WifiVaultRepository(application)
    private val _uiState = MutableStateFlow(
        repo.getThemeConfig().let { savedTheme ->
            WiFiDBUiState(
                isPasswordConfigured = repo.isPasswordConfigured(),
                darkTheme = savedTheme.isDark,
                themeConfig = savedTheme,
                flagSecure = repo.isFlagSecureEnabled(),
                autoCheckUpdates = repo.isAutoCheckUpdatesEnabled(),
                autoLockTimeout = repo.getAutoLockTimeout()
            )
        }
    )
    val uiState: StateFlow<WiFiDBUiState> = _uiState.asStateFlow()

    private var backgroundTimestampMs: Long? = null

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun setupInitialPassword(password: String) {
        repo.saveMasterPassword(password)
        _uiState.update {
            it.copy(
                isPasswordConfigured = true,
                isUnlocked = true,
                statusMessage = "Senha mestra configurada com segurança."
            )
        }
        loadVault()
    }

    fun verifyMasterPassword(password: String): Pair<Boolean, Long> {
        val lockout = repo.getLockoutRemainingSeconds()
        if (lockout > 0L) return false to lockout
        val ok = repo.verifyMasterPassword(password)
        if (ok) {
            unlockApp()
            return true to 0L
        }
        return false to repo.getLockoutRemainingSeconds()
    }

    fun resetMasterPasswordAfterDeviceAuth(newPassword: String) {
        repo.saveMasterPassword(newPassword)
        _uiState.update {
            it.copy(
                isPasswordConfigured = true,
                statusMessage = "Senha mestra redefinida com sucesso."
            )
        }
    }

    fun changeMasterPassword(current: String, next: String): Boolean {
        if (!repo.verifyMasterPassword(current)) return false
        repo.saveMasterPassword(next)
        _uiState.update { it.copy(statusMessage = "Senha mestra atualizada.") }
        return true
    }

    fun unlockApp() {
        backgroundTimestampMs = null
        _uiState.update { it.copy(isUnlocked = true) }
        loadVault()
    }

    fun lockApp() {
        backgroundTimestampMs = null
        _uiState.update {
            it.copy(
                isUnlocked = false,
                searchQuery = "",
                selectedNetwork = null,
                scannedNetworkPendingConfirm = null,
                duplicateCandidate = null,
                pendingEncryptedBackup = null,
                pendingImportedNetworks = null
            )
        }
    }

    fun onAppEnteredBackground() {
        if (!_uiState.value.isUnlocked) return
        val timeout = _uiState.value.autoLockTimeout
        if (timeout == AutoLockTimeout.IMMEDIATE) {
            lockApp()
        } else {
            backgroundTimestampMs = System.currentTimeMillis()
        }
    }

    fun onAppReturnedForeground() {
        val bgAt = backgroundTimestampMs ?: return
        backgroundTimestampMs = null
        if (!_uiState.value.isUnlocked) return
        val elapsed = System.currentTimeMillis() - bgAt
        if (elapsed >= _uiState.value.autoLockTimeout.millis) {
            lockApp()
        }
    }

    fun toggleDarkTheme() {
        val nextPreset = if (_uiState.value.themeConfig.isDark) {
            WifiThemePreset.CLARO
        } else {
            WifiThemePreset.SATURNO_ORBITA
        }
        applyThemePreset(nextPreset)
    }

    fun applyThemePreset(preset: WifiThemePreset) {
        updateThemeConfig(WifiThemeConfig.fromPreset(preset))
    }

    fun updateThemeConfig(config: WifiThemeConfig) {
        repo.setThemeConfig(config)
        _uiState.update { it.copy(darkTheme = config.isDark, themeConfig = config) }
    }

    fun setFlagSecure(enabled: Boolean) {
        repo.setFlagSecureEnabled(enabled)
        _uiState.update { it.copy(flagSecure = enabled) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        repo.setAutoCheckUpdatesEnabled(enabled)
        _uiState.update { it.copy(autoCheckUpdates = enabled) }
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        repo.setAutoLockTimeout(timeout)
        _uiState.update { it.copy(autoLockTimeout = timeout) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setScanningWifi(scanning: Boolean) {
        _uiState.update { it.copy(isScanningWifi = scanning) }
    }

    fun updateNearbyScanResults(results: List<NearbyWifiNetwork>, statusMessage: String? = null) {
        val savedSet = _uiState.value.networks.map { it.ssid.lowercase() }.toSet()
        val tagged = results
            .map { it.copy(isSaved = savedSet.contains(it.ssid.lowercase())) }
            .sortedWith(compareByDescending<NearbyWifiNetwork> { it.isSaved }.thenByDescending { it.levelDbm })
        _uiState.update {
            it.copy(
                nearbyNetworks = tagged,
                isScanningWifi = false,
                hasScannedWifi = true,
                statusMessage = statusMessage
            )
        }
    }

    fun clearNearbyScan() {
        _uiState.update { it.copy(nearbyNetworks = emptyList(), hasScannedWifi = false, isScanningWifi = false) }
    }

    fun selectNetwork(network: WifiNetwork?) {
        _uiState.update { it.copy(selectedNetwork = network) }
    }

    fun dismissScannedConfirmation() {
        _uiState.update { it.copy(scannedNetworkPendingConfirm = null) }
    }

    fun dismissDuplicateCandidate() {
        _uiState.update { it.copy(duplicateCandidate = null) }
    }

    fun dismissBackupDialogs() {
        _uiState.update {
            it.copy(pendingEncryptedBackup = null, pendingImportedNetworks = null)
        }
    }

    private fun loadVault() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                val loaded = repo.loadNetworks()
                _uiState.update { it.copy(networks = loaded, isBusy = false) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, statusMessage = "Erro ao descriptografar o cofre local.")
                }
            }
        }
    }

    fun addOrUpdateNetwork(
        editingId: String?,
        ssid: String,
        security: WifiSecurity,
        password: String,
        hidden: Boolean,
        notes: String,
        overwriteDuplicate: Boolean = false
    ) {
        val cleanSsid = ssid.trim()
        if (cleanSsid.isEmpty()) return
        val effectivePass = if (security == WifiSecurity.OPEN) "" else password

        val currentList = _uiState.value.networks.toMutableList()
        val existingBySsid = currentList.firstOrNull {
            it.ssid.equals(cleanSsid, ignoreCase = true) && it.id != editingId
        }

        if (existingBySsid != null && !overwriteDuplicate) {
            _uiState.update {
                it.copy(
                    duplicateCandidate = WifiNetwork(
                        id = editingId ?: existingBySsid.id,
                        ssid = cleanSsid,
                        security = security,
                        password = effectivePass,
                        hidden = hidden,
                        notes = notes.trim()
                    )
                )
            }
            return
        }

        val updatedNetwork = if (existingBySsid != null && overwriteDuplicate) {
            if (editingId != null && editingId != existingBySsid.id) {
                currentList.removeAll { it.id == editingId }
            }
            existingBySsid.copy(
                ssid = cleanSsid,
                security = security,
                password = effectivePass,
                hidden = hidden,
                notes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            ).also { item ->
                val idx = currentList.indexOfFirst { it.id == existingBySsid.id }
                if (idx >= 0) currentList[idx] = item else currentList.add(item)
            }
        } else if (editingId != null) {
            val idx = currentList.indexOfFirst { it.id == editingId }
            val item = WifiNetwork(
                id = editingId,
                ssid = cleanSsid,
                security = security,
                password = effectivePass,
                hidden = hidden,
                notes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
            if (idx >= 0) currentList[idx] = item else currentList.add(item)
            item
        } else {
            val item = WifiNetwork(
                ssid = cleanSsid,
                security = security,
                password = effectivePass,
                hidden = hidden,
                notes = notes.trim()
            )
            currentList.add(item)
            item
        }

        persistNetworks(currentList, selected = updatedNetwork, message = "Rede salva com sucesso.")
    }

    fun deleteNetwork(network: WifiNetwork) {
        val currentList = _uiState.value.networks.filterNot { it.id == network.id }
        val nextSelected = if (_uiState.value.selectedNetwork?.id == network.id) null else _uiState.value.selectedNetwork
        persistNetworks(currentList, selected = nextSelected, message = "Rede \"${network.ssid}\" excluída.")
    }

    fun deleteAllNetworks() {
        persistNetworks(emptyList(), selected = null, message = "Todas as redes foram excluídas.")
    }

    fun onQrPayloadScanned(rawContent: String) {
        val parsed = WifiQrParser.parse(rawContent)
        if (parsed == null) {
            _uiState.update { it.copy(statusMessage = "QR Code inválido ou não é uma rede Wi-Fi.") }
        } else {
            _uiState.update { it.copy(scannedNetworkPendingConfirm = parsed) }
        }
    }

    fun decodeQrFromGallery(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val text = QrBitmapHelper.decodeFromGalleryUri(context, uri)
            _uiState.update { it.copy(isBusy = false) }
            if (text != null) {
                onQrPayloadScanned(text)
            } else {
                _uiState.update { it.copy(statusMessage = "Nenhum QR Code Wi-Fi encontrado na imagem.") }
            }
        }
    }

    fun exportNetworks(uri: Uri, format: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                repo.exportToUri(uri, format, _uiState.value.networks)
                _uiState.update {
                    it.copy(isBusy = false, statusMessage = "Arquivo ${format.uppercase()} exportado com sucesso.")
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isBusy = false, statusMessage = "Falha ao exportar arquivo.") }
            }
        }
    }

    fun createBackup(uri: Uri, password: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                repo.writeBackupToUri(uri, password, _uiState.value.networks)
                val msg = if (!password.isNullOrBlank()) {
                    "Backup criptografado (AES-256-GCM) criado com sucesso."
                } else {
                    "Backup JSON criado com sucesso."
                }
                _uiState.update { it.copy(isBusy = false, statusMessage = msg) }
            } catch (_: Exception) {
                _uiState.update { it.copy(isBusy = false, statusMessage = "Erro ao criar arquivo de backup.") }
            }
        }
    }

    fun readBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                when (val result = repo.readBackupFromUri(uri)) {
                    is BackupReadResult.EncryptedEnvelope -> {
                        _uiState.update { it.copy(isBusy = false, pendingEncryptedBackup = result.envelope) }
                    }
                    is BackupReadResult.PlainNetworks -> {
                        if (result.networks.isEmpty()) {
                            _uiState.update {
                                it.copy(isBusy = false, statusMessage = "Nenhuma rede válida encontrada no backup.")
                            }
                        } else {
                            _uiState.update { it.copy(isBusy = false, pendingImportedNetworks = result.networks) }
                        }
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isBusy = false, statusMessage = "Arquivo de backup inválido ou incompatível.") }
            }
        }
    }

    fun decryptBackup(envelope: JSONObject, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            try {
                val networks = repo.decryptBackupEnvelope(envelope, password)
                if (networks.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            pendingEncryptedBackup = null,
                            statusMessage = "Nenhuma rede encontrada no backup."
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            pendingEncryptedBackup = null,
                            pendingImportedNetworks = networks
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, statusMessage = "Senha incorreta ou backup corrompido.")
                }
            }
        }
    }

    fun applyImportedNetworks(imported: List<WifiNetwork>, replaceAll: Boolean) {
        val nextList = if (replaceAll) {
            imported
        } else {
            val merged = _uiState.value.networks.toMutableList()
            for (item in imported) {
                val idx = merged.indexOfFirst { it.ssid.equals(item.ssid, ignoreCase = true) }
                if (idx >= 0) {
                    merged[idx] = merged[idx].copy(
                        security = item.security,
                        password = item.password,
                        hidden = item.hidden,
                        notes = item.notes.ifBlank { merged[idx].notes },
                        updatedAt = System.currentTimeMillis()
                    )
                } else {
                    merged.add(item)
                }
            }
            merged
        }
        _uiState.update { it.copy(pendingImportedNetworks = null) }
        persistNetworks(nextList, selected = null, message = "${imported.size} redes processadas na importação.")
    }

    private fun persistNetworks(
        list: List<WifiNetwork>,
        selected: WifiNetwork?,
        message: String
    ) {
        val sorted = list.sortedBy { it.ssid.lowercase() }
        val savedSet = sorted.map { it.ssid.lowercase() }.toSet()
        _uiState.update {
            it.copy(
                networks = sorted,
                nearbyNetworks = it.nearbyNetworks
                    .map { near -> near.copy(isSaved = savedSet.contains(near.ssid.lowercase())) }
                    .sortedWith(compareByDescending<NearbyWifiNetwork> { n -> n.isSaved }.thenByDescending { n -> n.levelDbm }),
                selectedNetwork = selected,
                duplicateCandidate = null,
                scannedNetworkPendingConfirm = null
            )
        }
        viewModelScope.launch {
            try {
                repo.saveNetworks(sorted)
                _uiState.update { it.copy(statusMessage = message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(statusMessage = "Erro ao salvar cofre criptografado.") }
            }
        }
    }
}
