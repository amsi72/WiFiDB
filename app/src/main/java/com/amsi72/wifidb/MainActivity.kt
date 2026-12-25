package com.amsi72.wifidb

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.amsi72.wifidb.data.WifiNetwork
import com.amsi72.wifidb.data.WifiSecurity
import com.amsi72.wifidb.ui.AuthScreen
import com.amsi72.wifidb.ui.NearbyWifiNetwork
import com.amsi72.wifidb.ui.QrScannerDialog
import com.amsi72.wifidb.ui.SetupPasswordScreen
import com.amsi72.wifidb.ui.VaultHomeScreen
import com.amsi72.wifidb.ui.WiFiDBTheme
import com.amsi72.wifidb.ui.WiFiDBViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {

    private val viewModel: WiFiDBViewModel by viewModels()

    private var pendingExportFormat: String = "json"
    private var pendingBackupPassword: String? = null
    private var showCameraScanner by mutableStateOf(false)
    private var showResetPasswordDialog by mutableStateOf(false)

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showCameraScanner = true
        } else {
            Toast.makeText(
                this,
                "Permissão de câmera negada. Você pode importar o QR Code pela Galeria.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val galleryPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.decodeQrFromGallery(this, uri)
        }
    }

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) {
            viewModel.exportNetworks(uri, pendingExportFormat)
        }
    }

    private val createBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.createBackup(uri, pendingBackupPassword)
        }
        pendingBackupPassword = null
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.readBackup(uri)
        }
    }

    private var activeWifiReceiver: BroadcastReceiver? = null
    private var activeNetworkCallback: ConnectivityManager.NetworkCallback? = null

    private val wifiPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val hasLocation = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocation) {
            performWifiScan()
        } else {
            Toast.makeText(
                this,
                "Permissão de localização necessária para vasculhar redes Wi-Fi.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val processObserver = object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
            viewModel.onAppEnteredBackground()
        }

        override fun onStart(owner: LifecycleOwner) {
            viewModel.onAppReturnedForeground()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ProcessLifecycleOwner.get().lifecycle.addObserver(processObserver)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.flagSecure) {
                if (state.flagSecure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(state.statusMessage) {
                val msg = state.statusMessage
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearStatusMessage()
                }
            }

            LaunchedEffect(state.isPasswordConfigured, state.isUnlocked) {
                if (state.isPasswordConfigured && !state.isUnlocked) {
                    authenticateWithBiometricOrCredential(onSuccess = { viewModel.unlockApp() })
                }
            }

            WiFiDBTheme(config = state.themeConfig) {
                when {
                    !state.isPasswordConfigured -> {
                        SetupPasswordScreen(onSetupComplete = viewModel::setupInitialPassword)
                    }

                    !state.isUnlocked -> {
                        AuthScreen(
                            onRequestBiometric = {
                                authenticateWithBiometricOrCredential(onSuccess = { viewModel.unlockApp() })
                            },
                            onVerifyPassword = viewModel::verifyMasterPassword,
                            onRequestPasswordResetWithDeviceAuth = {
                                authenticateWithBiometricOrCredential(
                                    subtitle = "Confirme sua identidade para redefinir a senha mestra.",
                                    onSuccess = { showResetPasswordDialog = true }
                                )
                            }
                        )
                    }

                    else -> {
                        BackHandler(enabled = state.selectedNetwork != null) {
                            viewModel.selectNetwork(null)
                        }

                        VaultHomeScreen(
                            state = state,
                            snackbarHostState = snackbarHostState,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectNetwork = viewModel::selectNetwork,
                            onLockNow = viewModel::lockApp,
                            onToggleTheme = viewModel::toggleDarkTheme,
                            onSaveNetwork = viewModel::addOrUpdateNetwork,
                            onDeleteNetwork = viewModel::deleteNetwork,
                            onDeleteAllNetworks = viewModel::deleteAllNetworks,
                            onCopyPassword = ::copyPasswordSecurely,
                            onShareNetwork = ::shareNetwork,
                            onOpenCameraScanner = ::requestCameraScanner,
                            onOpenGalleryPicker = { galleryPickerLauncher.launch("image/*") },
                            onLaunchExport = ::launchExport,
                            onLaunchCreateBackup = ::launchCreateBackup,
                            onLaunchImportBackup = { importBackupLauncher.launch(arrayOf("*/*")) },
                            onDecryptBackup = viewModel::decryptBackup,
                            onApplyImportedNetworks = viewModel::applyImportedNetworks,
                            onDismissBackupDialogs = viewModel::dismissBackupDialogs,
                            onDismissScannedConfirm = viewModel::dismissScannedConfirmation,
                            onDismissDuplicate = viewModel::dismissDuplicateCandidate,
                            onChangePassword = viewModel::changeMasterPassword,
                            onSetFlagSecure = viewModel::setFlagSecure,
                            onSetAutoCheckUpdates = viewModel::setAutoCheckUpdates,
                            onSetAutoLockTimeout = viewModel::setAutoLockTimeout,
                            onApplyThemePreset = viewModel::applyThemePreset,
                            onUpdateThemeConfig = viewModel::updateThemeConfig,
                            onScanWifi = ::requestWifiScan,
                            onClearWifiScan = viewModel::clearNearbyScan,
                            onConnectWifi = ::connectToWifi
                        )

                        if (showCameraScanner) {
                            QrScannerDialog(
                                onQrDecoded = { raw ->
                                    showCameraScanner = false
                                    viewModel.onQrPayloadScanned(raw)
                                },
                                onOpenGallery = { galleryPickerLauncher.launch("image/*") },
                                onDismiss = { showCameraScanner = false }
                            )
                        }
                    }
                }

                if (showResetPasswordDialog) {
                    var newPass by remember { mutableStateOf("") }
                    var confirmPass by remember { mutableStateOf("") }
                    var err by remember { mutableStateOf<String?>(null) }

                    AlertDialog(
                        onDismissRequest = { showResetPasswordDialog = false },
                        title = { Text("Redefinir Senha Mestra") },
                        text = {
                            androidx.compose.foundation.layout.Column {
                                OutlinedTextField(
                                    value = newPass,
                                    onValueChange = { newPass = it; err = null },
                                    label = { Text("Nova senha (mín. 4 caracteres)") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                                OutlinedTextField(
                                    value = confirmPass,
                                    onValueChange = { confirmPass = it; err = null },
                                    label = { Text("Confirmar nova senha") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                                if (err != null) {
                                    Text(err!!, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                val p1 = newPass.trim()
                                val p2 = confirmPass.trim()
                                when {
                                    p1.length < 4 -> err = "Mínimo de 4 caracteres."
                                    p1 != p2 -> err = "As senhas não conferem."
                                    else -> {
                                        showResetPasswordDialog = false
                                        viewModel.resetMasterPasswordAfterDeviceAuth(p1)
                                    }
                                }
                            }) { Text("Salvar") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showResetPasswordDialog = false }) { Text("Cancelar") }
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        unregisterActiveWifiReceiver()
        ProcessLifecycleOwner.get().lifecycle.removeObserver(processObserver)
        super.onDestroy()
    }

    private fun authenticateWithBiometricOrCredential(
        subtitle: String = "Confirme sua identidade para abrir o cofre",
        onSuccess: () -> Unit
    ) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val manager = BiometricManager.from(this)
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(
                this,
                "Biometria/PIN do aparelho indisponível. Use a senha mestra do aplicativo.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        Toast.makeText(this@MainActivity, errString, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("WiFiDB")
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    private fun requestCameraScanner() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            showCameraScanner = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun copyPasswordSecurely(network: WifiNetwork) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText("Senha Wi-Fi", network.password)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, "Senha de \"${network.ssid}\" copiada.", Toast.LENGTH_SHORT).show()
    }

    private fun shareNetwork(network: WifiNetwork) {
        val passLabel = network.password.ifEmpty { "(sem senha)" }
        val body = "Rede Wi-Fi: ${network.ssid}\nSegurança: ${network.security.label}\nSenha: $passLabel"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Wi-Fi: ${network.ssid}")
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startActivity(Intent.createChooser(intent, "Compartilhar rede Wi-Fi"))
    }

    private fun launchExport(format: String) {
        pendingExportFormat = format
        val tag = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ROOT).format(Date())
        exportLauncher.launch("wifidb_redes_$tag.$format")
    }

    private fun launchCreateBackup(password: String?) {
        pendingBackupPassword = password
        val tag = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ROOT).format(Date())
        val name = if (password.isNullOrBlank()) {
            "wifidb_backup_$tag.json"
        } else {
            "wifidb_backup_protegido_$tag.json"
        }
        createBackupLauncher.launch(name)
    }

    private fun requestWifiScan() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (needed.isNotEmpty()) {
            wifiPermissionLauncher.launch(needed.toTypedArray())
        } else {
            performWifiScan()
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun performWifiScan() {
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wifiManager == null) {
            Toast.makeText(this, "Serviço Wi-Fi indisponível.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!wifiManager.isWifiEnabled) {
            Toast.makeText(this, "Ative o Wi-Fi para vasculhar redes.", Toast.LENGTH_LONG).show()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startActivity(Intent(Settings.Panel.ACTION_WIFI))
            } else {
                startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
            }
            return
        }
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val isLocationOn = locationManager?.let {
            it.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                it.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        } ?: false
        if (!isLocationOn) {
            Toast.makeText(this, "Ative a Localização (GPS) para o Android liberar a varredura Wi-Fi.", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }

        unregisterActiveWifiReceiver()
        viewModel.setScanningWifi(true)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                unregisterActiveWifiReceiver()
                val results = readWifiScanResults(wifiManager)
                val msg = if (results.isEmpty()) "Nenhuma rede visível encontrada." else null
                viewModel.updateNearbyScanResults(results, msg)
            }
        }
        activeWifiReceiver = receiver
        val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }

        val started = try {
            wifiManager.startScan()
        } catch (_: Exception) {
            false
        }
        if (!started) {
            unregisterActiveWifiReceiver()
            val cached = readWifiScanResults(wifiManager)
            val msg = if (cached.isNotEmpty()) {
                "Exibindo último resultado (limite do sistema Android)."
            } else {
                "Não foi possível iniciar a varredura agora."
            }
            viewModel.updateNearbyScanResults(cached, msg)
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun readWifiScanResults(wifiManager: WifiManager): List<NearbyWifiNetwork> {
        val raw = try {
            wifiManager.scanResults
        } catch (_: Exception) {
            emptyList()
        }
        val bySsid = linkedMapOf<String, NearbyWifiNetwork>()
        for (sr in raw) {
            val ssid = sr.SSID?.trim().orEmpty()
            if (ssid.isEmpty()) continue
            val sec = parseSecurityFromCapabilities(sr.capabilities)
            val candidate = NearbyWifiNetwork(
                ssid = ssid,
                levelDbm = sr.level,
                security = sec
            )
            val existing = bySsid[ssid.lowercase(Locale.ROOT)]
            if (existing == null || candidate.levelDbm > existing.levelDbm) {
                bySsid[ssid.lowercase(Locale.ROOT)] = candidate
            }
        }
        return bySsid.values.toList()
    }

    private fun parseSecurityFromCapabilities(caps: String?): WifiSecurity {
        val upper = caps?.uppercase(Locale.ROOT).orEmpty()
        return when {
            upper.contains("SAE") || upper.contains("WPA3") -> WifiSecurity.WPA3
            upper.contains("WPA") || upper.contains("RSN") -> WifiSecurity.WPA_WPA2
            upper.contains("WEP") -> WifiSecurity.WEP
            else -> WifiSecurity.OPEN
        }
    }

    private fun connectToWifi(network: WifiNetwork) {
        if (network.password.isNotEmpty()) {
            copyPasswordSecurely(network)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && network.security != WifiSecurity.WEP) {
            try {
                val specifierBuilder = WifiNetworkSpecifier.Builder().setSsid(network.ssid)
                if (network.security == WifiSecurity.WPA3 && network.password.isNotEmpty()) {
                    specifierBuilder.setWpa3Passphrase(network.password)
                } else if (network.security != WifiSecurity.OPEN && network.password.isNotEmpty()) {
                    specifierBuilder.setWpa2Passphrase(network.password)
                }
                val request = NetworkRequest.Builder()
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .setNetworkSpecifier(specifierBuilder.build())
                    .build()

                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                if (cm != null) {
                    activeNetworkCallback?.let { runCatching { cm.unregisterNetworkCallback(it) } }
                    val cb = object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(net: Network) {
                            runOnUiThread {
                                Toast.makeText(this@MainActivity, "Conectado a \"${network.ssid}\"!", Toast.LENGTH_SHORT).show()
                            }
                        }

                        override fun onUnavailable() {
                            runOnUiThread {
                                Toast.makeText(this@MainActivity, "Não foi possível conectar a \"${network.ssid}\". Senha copiada.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    activeNetworkCallback = cb
                    cm.requestNetwork(request, cb)
                    return
                }
            } catch (_: Exception) {
                // Fallback abaixo
            }
        }
        Toast.makeText(this, "Senha copiada. Selecione \"${network.ssid}\" nas configurações de Wi-Fi.", Toast.LENGTH_LONG).show()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
            } else {
                startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
            }
        } catch (_: Exception) { }
    }

    private fun unregisterActiveWifiReceiver() {
        activeWifiReceiver?.let {
            runCatching { unregisterReceiver(it) }
            activeWifiReceiver = null
        }
    }
}
