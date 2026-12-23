package com.amsi72.wifidb.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amsi72.wifidb.BuildConfig
import com.amsi72.wifidb.data.AutoLockTimeout
import com.amsi72.wifidb.data.WifiNetwork
import com.amsi72.wifidb.data.WifiQrParser
import com.amsi72.wifidb.data.WifiSecurity
import com.amsi72.wifidb.qr.QrBitmapHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultHomeScreen(
    state: WiFiDBUiState,
    snackbarHostState: SnackbarHostState,
    onSearchChange: (String) -> Unit,
    onSelectNetwork: (WifiNetwork?) -> Unit,
    onLockNow: () -> Unit,
    onToggleTheme: () -> Unit,
    onSaveNetwork: (String?, String, WifiSecurity, String, Boolean, String, Boolean) -> Unit,
    onDeleteNetwork: (WifiNetwork) -> Unit,
    onDeleteAllNetworks: () -> Unit,
    onCopyPassword: (WifiNetwork) -> Unit,
    onShareNetwork: (WifiNetwork) -> Unit,
    onOpenCameraScanner: () -> Unit,
    onOpenGalleryPicker: () -> Unit,
    onLaunchExport: (String) -> Unit,
    onLaunchCreateBackup: (String?) -> Unit,
    onLaunchImportBackup: () -> Unit,
    onDecryptBackup: (org.json.JSONObject, String) -> Unit,
    onApplyImportedNetworks: (List<WifiNetwork>, Boolean) -> Unit,
    onDismissBackupDialogs: () -> Unit,
    onDismissScannedConfirm: () -> Unit,
    onDismissDuplicate: () -> Unit,
    onChangePassword: (String, String) -> Boolean,
    onSetFlagSecure: (Boolean) -> Unit,
    onSetAutoLockTimeout: (AutoLockTimeout) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showAddChoices by remember { mutableStateOf(false) }
    var editingNetwork by remember { mutableStateOf<WifiNetwork?>(null) }
    var showEditForm by remember { mutableStateOf(false) }
    var showAllNetworksDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showBackupMenu by remember { mutableStateOf(false) }
    var showCreateBackupDialog by remember { mutableStateOf(false) }
    var showSecuritySettings by remember { mutableStateOf(false) }
    var showChangePassDialog by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingDeleteNetwork by remember { mutableStateOf<WifiNetwork?>(null) }

    val filteredNetworks = remember(state.networks, state.searchQuery) {
        val q = state.searchQuery.trim()
        if (q.isEmpty()) state.networks
        else state.networks.filter {
            it.ssid.contains(q, ignoreCase = true) || it.notes.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (state.selectedNetwork != null) state.selectedNetwork.ssid else "WiFiDB",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (state.selectedNetwork != null) {
                        IconButton(onClick = { onSelectNetwork(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    } else {
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Todas as redes (${state.networks.size})") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null) },
                                    onClick = {
                                        showMenu = false
                                        showAllNetworksDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Exportar (PDF / TXT / JSON)") },
                                    leadingIcon = { Icon(Icons.Default.Share, null) },
                                    onClick = {
                                        showMenu = false
                                        showExportDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Backup & Restauração") },
                                    leadingIcon = { Icon(Icons.Default.Security, null) },
                                    onClick = {
                                        showMenu = false
                                        showBackupMenu = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Segurança & Auto-Bloqueio") },
                                    leadingIcon = { Icon(Icons.Default.Lock, null) },
                                    onClick = {
                                        showMenu = false
                                        showSecuritySettings = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Alterar senha mestra") },
                                    leadingIcon = { Icon(Icons.Default.Edit, null) },
                                    onClick = {
                                        showMenu = false
                                        showChangePassDialog = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Excluir tudo", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showMenu = false
                                        showDeleteAllConfirm = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sobre") },
                                    leadingIcon = { Icon(Icons.Default.Info, null) },
                                    onClick = {
                                        showMenu = false
                                        showAboutDialog = true
                                    }
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (state.darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Alternar tema"
                        )
                    }
                    IconButton(onClick = onLockNow) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Bloquear cofre",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.selectedNetwork == null) {
                FloatingActionButton(onClick = { showAddChoices = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar rede")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.selectedNetwork != null) {
                NetworkDetailView(
                    network = state.selectedNetwork,
                    onCopyPassword = { onCopyPassword(state.selectedNetwork) },
                    onShare = { onShareNetwork(state.selectedNetwork) },
                    onEdit = {
                        editingNetwork = state.selectedNetwork
                        showEditForm = true
                    },
                    onDelete = { pendingDeleteNetwork = state.selectedNetwork }
                )
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Pesquisar rede (SSID) ou nota...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpar")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredNetworks.size} ${if (filteredNetworks.size == 1) "rede" else "redes"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { showAllNetworksDialog = true }) {
                            Text("Ver tabela completa")
                        }
                    }

                    if (filteredNetworks.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wifi,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = if (state.networks.isEmpty()) {
                                        "Seu cofre WiFiDB está vazio.\nToque em + para cadastrar ou ler um QR Code."
                                    } else {
                                        "Nenhuma rede encontrada para \"${state.searchQuery}\"."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredNetworks, key = { it.id }) { net ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectNetwork(net) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WifiLock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = net.ssid,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(net.security.label)
                                                    if (net.hidden) append(" • Oculta")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onCopyPassword(net) }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar senha")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddChoices) {
        AlertDialog(
            onDismissRequest = { showAddChoices = false },
            title = { Text("Adicionar Rede Wi-Fi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showAddChoices = false
                            editingNetwork = null
                            showEditForm = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Edit, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Cadastrar manualmente")
                    }
                    OutlinedButton(
                        onClick = {
                            showAddChoices = false
                            onOpenCameraScanner()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.QrCodeScanner, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Ler QR Code (Câmera)")
                    }
                    OutlinedButton(
                        onClick = {
                            showAddChoices = false
                            onOpenGalleryPicker()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Importar imagem da Galeria")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddChoices = false }) { Text("Cancelar") }
            }
        )
    }

    if (showEditForm) {
        NetworkFormDialog(
            initial = editingNetwork,
            title = if (editingNetwork == null) "Nova Rede Wi-Fi" else "Editar Rede",
            onConfirm = { ssid, sec, pass, hidden, notes ->
                showEditForm = false
                onSaveNetwork(editingNetwork?.id, ssid, sec, pass, hidden, notes, false)
            },
            onDismiss = { showEditForm = false }
        )
    }

    if (state.scannedNetworkPendingConfirm != null) {
        NetworkFormDialog(
            initial = state.scannedNetworkPendingConfirm,
            title = "Confirmar Rede do QR Code",
            onConfirm = { ssid, sec, pass, hidden, notes ->
                onDismissScannedConfirm()
                onSaveNetwork(null, ssid, sec, pass, hidden, notes, false)
            },
            onDismiss = onDismissScannedConfirm
        )
    }

    if (state.duplicateCandidate != null) {
        val dup = state.duplicateCandidate
        AlertDialog(
            onDismissRequest = onDismissDuplicate,
            title = { Text("Rede já cadastrada") },
            text = { Text("A rede \"${dup.ssid}\" já existe no cofre. Deseja atualizar os dados existentes?") },
            confirmButton = {
                Button(onClick = {
                    onSaveNetwork(dup.id, dup.ssid, dup.security, dup.password, dup.hidden, dup.notes, true)
                }) { Text("Atualizar") }
            },
            dismissButton = {
                TextButton(onClick = onDismissDuplicate) { Text("Cancelar") }
            }
        )
    }

    if (pendingDeleteNetwork != null) {
        val target = pendingDeleteNetwork!!
        AlertDialog(
            onDismissRequest = { pendingDeleteNetwork = null },
            title = { Text("Excluir rede") },
            text = { Text("Deseja excluir \"${target.ssid}\" permanentemente?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        pendingDeleteNetwork = null
                        onDeleteNetwork(target)
                    }
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNetwork = null }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            title = { Text("Excluir todo o cofre") },
            text = { Text("Tem certeza que deseja apagar todas as ${state.networks.size} redes salvas?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteAllConfirm = false
                        onDeleteAllNetworks()
                    }
                ) { Text("Excluir tudo") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    if (showAllNetworksDialog) {
        AllNetworksTableDialog(
            networks = state.networks,
            onSelect = {
                showAllNetworksDialog = false
                onSelectNetwork(it)
            },
            onEdit = {
                showAllNetworksDialog = false
                editingNetwork = it
                showEditForm = true
            },
            onDelete = { pendingDeleteNetwork = it },
            onDismiss = { showAllNetworksDialog = false }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Exportar Redes") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showExportDialog = false; onLaunchExport("pdf") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Exportar em PDF (.pdf)") }
                    OutlinedButton(
                        onClick = { showExportDialog = false; onLaunchExport("txt") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Exportar em Texto (.txt)") }
                    OutlinedButton(
                        onClick = { showExportDialog = false; onLaunchExport("json") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Exportar em JSON (.json)") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showExportDialog = false }) { Text("Fechar") } }
        )
    }

    if (showBackupMenu) {
        AlertDialog(
            onDismissRequest = { showBackupMenu = false },
            title = { Text("Backup & Restauração") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showBackupMenu = false; showCreateBackupDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Criar Backup") }
                    OutlinedButton(
                        onClick = { showBackupMenu = false; onLaunchImportBackup() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Importar Backup") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showBackupMenu = false }) { Text("Cancelar") } }
        )
    }

    if (showCreateBackupDialog) {
        var backupPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateBackupDialog = false },
            title = { Text("Criar Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Informe uma senha para criptografar com AES-256-GCM (recomendado), ou deixe em branco para JSON simples.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = backupPass,
                        onValueChange = { backupPass = it },
                        label = { Text("Senha do backup (opcional)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showCreateBackupDialog = false
                    onLaunchCreateBackup(backupPass.trim().ifEmpty { null })
                }) { Text("Salvar arquivo") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateBackupDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (state.pendingEncryptedBackup != null) {
        var decPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = onDismissBackupDialogs,
            title = { Text("Backup Criptografado") },
            text = {
                OutlinedTextField(
                    value = decPass,
                    onValueChange = { decPass = it },
                    label = { Text("Senha do backup") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDecryptBackup(state.pendingEncryptedBackup, decPass.trim())
                }) { Text("Desbloquear") }
            },
            dismissButton = {
                TextButton(onClick = onDismissBackupDialogs) { Text("Cancelar") }
            }
        )
    }

    if (state.pendingImportedNetworks != null) {
        val list = state.pendingImportedNetworks
        AlertDialog(
            onDismissRequest = onDismissBackupDialogs,
            title = { Text("Importar ${list.size} redes") },
            text = { Text("Deseja mesclar com as redes atuais ou substituir toda a base?") },
            confirmButton = {
                Button(onClick = { onApplyImportedNetworks(list, false) }) { Text("Mesclar") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onApplyImportedNetworks(list, true) }) { Text("Substituir tudo") }
                    TextButton(onClick = onDismissBackupDialogs) { Text("Cancelar") }
                }
            }
        )
    }

    if (showSecuritySettings) {
        SecuritySettingsDialog(
            flagSecure = state.flagSecure,
            autoLockTimeout = state.autoLockTimeout,
            onToggleFlagSecure = onSetFlagSecure,
            onSelectTimeout = onSetAutoLockTimeout,
            onDismiss = { showSecuritySettings = false }
        )
    }

    if (showChangePassDialog) {
        ChangePasswordDialog(
            onChangePassword = onChangePassword,
            onDismiss = { showChangePassDialog = false }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Sobre o WiFiDB") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("WiFiDB v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold)
                    Text("Cofre offline seguro de redes Wi-Fi com criptografia local via Android Keystore (AES-256-GCM), CameraX e Jetpack Compose.")
                    Text("© Amsi72", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun NetworkDetailView(
    network: WifiNetwork,
    onCopyPassword: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showPassword by remember(network.id) { mutableStateOf(false) }
    var qrBitmap by remember(network) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(network) {
        qrBitmap = QrBitmapHelper.generateQrBitmap(WifiQrParser.toQrPayload(network), 512)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = {}, label = { Text(network.security.label) })
                    if (network.hidden) {
                        AssistChip(onClick = {}, label = { Text("Rede Oculta") })
                    }
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopyPassword() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Senha", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = when {
                                    network.password.isEmpty() -> "(sem senha)"
                                    showPassword -> network.password
                                    else -> "••••••••••••"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        if (network.password.isNotEmpty()) {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Mostrar/Ocultar"
                                )
                            }
                        }
                        IconButton(onClick = onCopyPassword) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copiar")
                        }
                    }
                }

                if (network.notes.isNotBlank()) {
                    Text(
                        text = network.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = qrBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "QR Code Wi-Fi",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator()
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Enviar", maxLines = 1)
                    }
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Editar", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Excluir", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkFormDialog(
    initial: WifiNetwork?,
    title: String,
    onConfirm: (String, WifiSecurity, String, Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    var ssid by remember { mutableStateOf(initial?.ssid ?: "") }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var security by remember { mutableStateOf(initial?.security ?: WifiSecurity.WPA_WPA2) }
    var hidden by remember { mutableStateOf(initial?.hidden ?: false) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ssid,
                    onValueChange = { ssid = it; errorText = null },
                    label = { Text("Nome da rede (SSID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Segurança", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WifiSecurity.entries.forEach { sec ->
                        FilterChip(
                            selected = security == sec,
                            onClick = { security = sec },
                            label = {
                                Text(
                                    text = when (sec) {
                                        WifiSecurity.WPA_WPA2 -> "WPA2"
                                        WifiSecurity.WPA3 -> "WPA3"
                                        WifiSecurity.WEP -> "WEP"
                                        WifiSecurity.OPEN -> "Aberta"
                                    },
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                if (security != WifiSecurity.OPEN) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Senha") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rede oculta (Hidden SSID)")
                    Switch(checked = hidden, onCheckedChange = { hidden = it })
                }

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (ssid.trim().isEmpty()) {
                    errorText = "Informe o nome da rede (SSID)."
                } else {
                    onConfirm(ssid.trim(), security, password, hidden, notes)
                }
            }) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun AllNetworksTableDialog(
    networks: List<WifiNetwork>,
    onSelect: (WifiNetwork) -> Unit,
    onEdit: (WifiNetwork) -> Unit,
    onDelete: (WifiNetwork) -> Unit,
    onDismiss: () -> Unit
) {
    var revealAll by remember { mutableStateOf(false) }
    val revealedIds = remember { mutableStateMapOf<String, Boolean>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(560.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Todas as redes (${networks.size})", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = { revealAll = !revealAll }) {
                        Icon(
                            imageVector = if (revealAll) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Mostrar/Ocultar todas"
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(networks, key = { it.id }) { net ->
                        val isVisible = revealAll || (revealedIds[net.id] == true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { onSelect(net) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(net.ssid, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = when {
                                        net.password.isEmpty() -> "(sem senha)"
                                        isVisible -> net.password
                                        else -> "••••••••"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            if (net.password.isNotEmpty()) {
                                IconButton(onClick = { revealedIds[net.id] = !(revealedIds[net.id] ?: false) }) {
                                    Icon(
                                        imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Revelar"
                                    )
                                }
                            }
                            IconButton(onClick = { onEdit(net) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar")
                            }
                            IconButton(onClick = { onDelete(net) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Fechar")
                }
            }
        }
    }
}

@Composable
private fun SecuritySettingsDialog(
    flagSecure: Boolean,
    autoLockTimeout: AutoLockTimeout,
    onToggleFlagSecure: (Boolean) -> Unit,
    onSelectTimeout: (AutoLockTimeout) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Segurança & Auto-Bloqueio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bloquear capturas de tela", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Ativa FLAG_SECURE contra prints e miniaturas recentes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = flagSecure, onCheckedChange = onToggleFlagSecure)
                }
                HorizontalDivider()
                Text("Tempo para auto-bloqueio em segundo plano", fontWeight = FontWeight.SemiBold)
                AutoLockTimeout.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTimeout(option) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = autoLockTimeout == option,
                            onClick = { onSelectTimeout(option) }
                        )
                        Text(option.label)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Concluir") }
        }
    )
}

@Composable
private fun ChangePasswordDialog(
    onChangePassword: (String, String) -> Boolean,
    onDismiss: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alterar Senha Mestra") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = current,
                    onValueChange = { current = it; error = null },
                    label = { Text("Senha atual") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = next,
                    onValueChange = { next = it; error = null },
                    label = { Text("Nova senha (mín. 4 caracteres)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text("Confirmar nova senha") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val n = next.trim()
                val c = confirm.trim()
                when {
                    n.length < 4 -> error = "A nova senha deve ter pelo menos 4 caracteres."
                    n != c -> error = "A confirmação não confere."
                    !onChangePassword(current.trim(), n) -> error = "Senha atual incorreta."
                    else -> onDismiss()
                }
            }) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
