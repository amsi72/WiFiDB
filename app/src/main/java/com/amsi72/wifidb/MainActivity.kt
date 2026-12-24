package com.amsi72.wifidb

import android.Manifest
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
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
import com.amsi72.wifidb.ui.AuthScreen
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
                            onUpdateThemeConfig = viewModel::updateThemeConfig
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
}
