package com.amsi72.wifidb.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiLock
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amsi72.wifidb.BuildConfig
import com.amsi72.wifidb.data.AutoLockTimeout
import com.amsi72.wifidb.data.WifiNetwork
import com.amsi72.wifidb.data.WifiQrParser
import com.amsi72.wifidb.data.WifiSecurity
import com.amsi72.wifidb.qr.QrBitmapHelper
import org.json.JSONObject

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
    onDecryptBackup: (JSONObject, String) -> Unit,
    onApplyImportedNetworks: (List<WifiNetwork>, Boolean) -> Unit,
    onDismissBackupDialogs: () -> Unit,
    onDismissScannedConfirm: () -> Unit,
    onDismissDuplicate: () -> Unit,
    onChangePassword: (String, String) -> Boolean,
    onSetFlagSecure: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onSetAutoLockTimeout: (AutoLockTimeout) -> Unit,
    onApplyThemePreset: (WifiThemePreset) -> Unit,
    onUpdateThemeConfig: (WifiThemeConfig) -> Unit,
    onScanWifi: () -> Unit,
    onClearWifiScan: () -> Unit,
    onConnectWifi: (WifiNetwork) -> Unit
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
    var showSettingsMenu by remember { mutableStateOf(false) }
    var showColorsDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingDeleteNetwork by remember { mutableStateOf<WifiNetwork?>(null) }

    val filteredNetworks = remember(state.networks, state.searchQuery) {
        val q = state.searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else state.networks.filter {
            it.ssid.contains(q, ignoreCase = true) || it.notes.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            if (state.isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }

            if (state.selectedNetwork != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CircleOutlinedIconButton(
                        onClick = { onSelectNetwork(null) },
                        contentDescription = "Voltar"
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = state.selectedNetwork.ssid,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        textAlign = TextAlign.Center
                    )
                    HighlightedLockButton(
                        darkTheme = state.darkTheme,
                        size = 38.dp,
                        onClick = onLockNow
                    )
                }

                NetworkDetailView(
                    darkTheme = state.darkTheme,
                    network = state.selectedNetwork,
                    onCopyPassword = { onCopyPassword(state.selectedNetwork) },
                    onShare = { onShareNetwork(state.selectedNetwork) },
                    onEdit = {
                        editingNetwork = state.selectedNetwork
                        showEditForm = true
                    },
                    onDelete = { pendingDeleteNetwork = state.selectedNetwork },
                    onBack = { onSelectNetwork(null) }
                )
            } else {
                // Topo: botão hambúrguer circular (esq.), logo centralizada, alternância de tema circular (dir.)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 12.dp)
                ) {
                    Box(modifier = Modifier.align(Alignment.TopStart)) {
                        CircleOutlinedIconButton(
                            onClick = { showMenu = true },
                            contentDescription = "Menu de opções"
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Menu",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.width(220.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Cores", fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Palette,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showColorsDialog = true
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            DropdownMenuItem(
                                text = { Text("Configurações", fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showSettingsMenu = true
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            DropdownMenuItem(
                                text = { Text("Apoiar o projeto", fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.FavoriteBorder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showSupportDialog = true
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            DropdownMenuItem(
                                text = { Text("Sobre", fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showAboutDialog = true
                                }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = 30.dp, bottom = 8.dp)
                    ) {
                        Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.amsi72.wifidb.R.drawable.ic_about_logo),
                            contentDescription = "Logo WiFiDB",
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "WiFiDB",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    CircleOutlinedIconButton(
                        onClick = onToggleTheme,
                        contentDescription = if (state.darkTheme) "Mudar para tema claro" else "Mudar para tema escuro",
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            imageVector = if (state.darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Alternar tema",
                            tint = if (state.darkTheme) Color(0xFFFFC107) else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Campo de pesquisa em pílula
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "Digite o nome da rede",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Limpar pesquisa",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 10.dp)
                )

                // Botões centralizados: "Adicionar Rede" e "Vasculhar redes"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showAddChoices = true },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            text = "Adicionar Rede",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onScanWifi,
                        enabled = !state.isScanningWifi,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        if (state.isScanningWifi) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buscando...", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Wifi,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Vasculhar redes", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Cadeado circular destacado centralizado logo abaixo dos botões
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    HighlightedLockButton(
                        darkTheme = state.darkTheme,
                        size = 38.dp,
                        onClick = onLockNow
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Resultados da pesquisa OU redes próximas vasculhadas
                if (state.searchQuery.trim().isNotEmpty()) {
                    if (filteredNetworks.isEmpty()) {
                        Text(
                            text = "Nenhuma rede encontrada.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(filteredNetworks, key = { _, item -> item.id }) { _, net ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectNetwork(net) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WifiLock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = net.ssid,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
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
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copiar senha",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (state.hasScannedWifi) {
                    val revealedScanPasswords = remember { mutableStateMapOf<String, Boolean>() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val savedCount = state.nearbyNetworks.count { it.isSaved }
                        Text(
                            text = "Redes próximas: ${state.nearbyNetworks.size} ($savedCount salvas)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = onClearWifiScan) {
                            Text("Limpar", fontSize = 12.5.sp)
                        }
                    }

                    if (state.nearbyNetworks.isEmpty()) {
                        Text(
                            text = "Nenhuma rede Wi-Fi visível no momento.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(state.nearbyNetworks, key = { _, item -> "scan_${item.ssid.lowercase()}" }) { _, near ->
                                val matched = state.networks.firstOrNull { it.ssid.equals(near.ssid, ignoreCase = true) }
                                val isRevealed = revealedScanPasswords[near.ssid] == true

                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(
                                        width = if (matched != null) 1.5.dp else 1.dp,
                                        color = if (matched != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (matched != null) {
                                                onSelectNetwork(matched)
                                            } else {
                                                editingNetwork = WifiNetwork(
                                                    ssid = near.ssid,
                                                    security = near.security
                                                )
                                                showEditForm = true
                                            }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (matched != null) Icons.Default.WifiLock else Icons.Default.Wifi,
                                                contentDescription = null,
                                                tint = if (matched != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = near.ssid,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${near.security.label} • ${near.levelDbm} dBm" + if (matched != null) " • Salva no cofre" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (matched != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (matched == null) {
                                                OutlinedButton(
                                                    onClick = {
                                                        editingNetwork = WifiNetwork(
                                                            ssid = near.ssid,
                                                            security = near.security
                                                        )
                                                        showEditForm = true
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(34.dp)
                                                ) {
                                                    Text("+ Cadastrar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }

                                        if (matched != null) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.background)
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = when {
                                                        matched.password.isEmpty() -> "(sem senha)"
                                                        isRevealed -> matched.password
                                                        else -> "••••••••"
                                                    },
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (matched.password.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = { revealedScanPasswords[near.ssid] = !isRevealed },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                            contentDescription = "Mostrar ou ocultar senha",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onCopyPassword(matched) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ContentCopy,
                                                            contentDescription = "Copiar senha",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Button(
                                                    onClick = { onConnectWifi(matched) },
                                                    shape = RoundedCornerShape(999.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Text("Conectar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
        }
    }

    if (showSettingsMenu) {
        OptionListPillDialog(
            title = "Configurações",
            darkTheme = state.darkTheme,
            options = listOf(
                "Listar",
                "Exportar",
                "Backup",
                "Alterar senha",
                "Segurança & Auto-Bloqueio",
                "Excluir"
            ),
            onLockNow = {
                showSettingsMenu = false
                onLockNow()
            },
            onSelect = { index ->
                showSettingsMenu = false
                when (index) {
                    0 -> showAllNetworksDialog = true
                    1 -> showExportDialog = true
                    2 -> showBackupMenu = true
                    3 -> showChangePassDialog = true
                    4 -> showSecuritySettings = true
                    5 -> showDeleteAllConfirm = true
                }
            },
            onDismiss = { showSettingsMenu = false }
        )
    }

    if (showAddChoices) {
        OptionListPillDialog(
            title = "Adicionar Rede",
            darkTheme = state.darkTheme,
            options = listOf(
                "Cadastrar manualmente",
                "Ler QR Code (Câmera)",
                "Galeria (Imagem / Print)"
            ),
            onLockNow = {
                showAddChoices = false
                onLockNow()
            },
            onSelect = { index ->
                showAddChoices = false
                when (index) {
                    0 -> {
                        editingNetwork = null
                        showEditForm = true
                    }
                    1 -> onOpenCameraScanner()
                    2 -> onOpenGalleryPicker()
                }
            },
            onDismiss = { showAddChoices = false }
        )
    }

    if (showEditForm) {
        NetworkFormDialog(
            initial = editingNetwork,
            title = if (editingNetwork == null) "Adicionar Rede" else "Editar rede",
            darkTheme = state.darkTheme,
            onLockNow = {
                showEditForm = false
                onLockNow()
            },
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
            title = "Confirmar rede lida",
            darkTheme = state.darkTheme,
            onLockNow = {
                onDismissScannedConfirm()
                onLockNow()
            },
            onConfirm = { ssid, sec, pass, hidden, notes ->
                onDismissScannedConfirm()
                onSaveNetwork(null, ssid, sec, pass, hidden, notes, false)
            },
            onDismiss = onDismissScannedConfirm
        )
    }

    if (state.duplicateCandidate != null) {
        val dup = state.duplicateCandidate
        ThemedBorderedDialog(
            title = "Rede já cadastrada",
            centerTitle = false,
            darkTheme = state.darkTheme,
            onLockNow = onLockNow,
            onDismiss = onDismissDuplicate,
            negativeText = "Cancelar",
            positiveText = "Atualizar",
            onPositive = {
                onSaveNetwork(dup.id, dup.ssid, dup.security, dup.password, dup.hidden, dup.notes, true)
            }
        ) {
            Text(
                text = "A rede \"${dup.ssid}\" já está cadastrada. Deseja atualizar os dados existentes ou cancelar?",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (pendingDeleteNetwork != null) {
        val target = pendingDeleteNetwork!!
        ThemedBorderedDialog(
            title = "Excluir rede",
            centerTitle = false,
            darkTheme = state.darkTheme,
            onLockNow = {
                pendingDeleteNetwork = null
                onLockNow()
            },
            onDismiss = { pendingDeleteNetwork = null },
            negativeText = "Cancelar",
            positiveText = "Excluir",
            onPositive = {
                pendingDeleteNetwork = null
                onDeleteNetwork(target)
            }
        ) {
            Text(
                text = "Deseja excluir \"${target.ssid}\"?",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (showDeleteAllConfirm) {
        ThemedBorderedDialog(
            title = "Excluir",
            centerTitle = false,
            darkTheme = state.darkTheme,
            onLockNow = {
                showDeleteAllConfirm = false
                onLockNow()
            },
            onDismiss = { showDeleteAllConfirm = false },
            negativeText = "Cancelar",
            positiveText = "Excluir tudo",
            onPositive = {
                showDeleteAllConfirm = false
                onDeleteAllNetworks()
            }
        ) {
            Text(
                text = "Tem certeza de que deseja apagar todas as ${state.networks.size} redes e senhas salvas neste aplicativo?",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (showAllNetworksDialog) {
        AllNetworksTableDialog(
            networks = state.networks,
            darkTheme = state.darkTheme,
            onLockNow = {
                showAllNetworksDialog = false
                onLockNow()
            },
            onSelect = {
                showAllNetworksDialog = false
                onSelectNetwork(it)
            },
            onEdit = {
                editingNetwork = it
                showEditForm = true
            },
            onDelete = { pendingDeleteNetwork = it },
            onDismiss = { showAllNetworksDialog = false }
        )
    }

    if (showExportDialog) {
        OptionListPillDialog(
            title = "Exportar redes",
            darkTheme = state.darkTheme,
            options = listOf(
                "Exportar em PDF (.pdf)",
                "Exportar em Texto (.txt)",
                "Exportar em JSON (.json)"
            ),
            onLockNow = {
                showExportDialog = false
                onLockNow()
            },
            onSelect = { index ->
                showExportDialog = false
                when (index) {
                    0 -> onLaunchExport("pdf")
                    1 -> onLaunchExport("txt")
                    2 -> onLaunchExport("json")
                }
            },
            onDismiss = { showExportDialog = false }
        )
    }

    if (showBackupMenu) {
        OptionListPillDialog(
            title = "Backup",
            darkTheme = state.darkTheme,
            options = listOf(
                "Criar backup",
                "Importar backup"
            ),
            onLockNow = {
                showBackupMenu = false
                onLockNow()
            },
            onSelect = { index ->
                showBackupMenu = false
                when (index) {
                    0 -> showCreateBackupDialog = true
                    1 -> onLaunchImportBackup()
                }
            },
            onDismiss = { showBackupMenu = false }
        )
    }

    if (showCreateBackupDialog) {
        var backupPass by remember { mutableStateOf("") }
        ThemedBorderedDialog(
            title = "Criar backup",
            centerTitle = false,
            darkTheme = state.darkTheme,
            onLockNow = {
                showCreateBackupDialog = false
                onLockNow()
            },
            onDismiss = { showCreateBackupDialog = false },
            negativeText = "Cancelar",
            positiveText = "Salvar arquivo",
            onPositive = {
                showCreateBackupDialog = false
                onLaunchCreateBackup(backupPass.trim().ifEmpty { null })
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Para criptografar o backup com AES-256-GCM, informe uma senha abaixo.\nDeixe em branco para salvar sem senha.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                PillOutlinedInput(
                    value = backupPass,
                    onValueChange = { backupPass = it },
                    placeholder = "Senha de criptografia (opcional)",
                    isPassword = true
                )
            }
        }
    }

    if (state.pendingEncryptedBackup != null) {
        var decPass by remember { mutableStateOf("") }
        ThemedBorderedDialog(
            title = "Backup criptografado",
            centerTitle = false,
            darkTheme = state.darkTheme,
            onLockNow = {
                onDismissBackupDialogs()
                onLockNow()
            },
            onDismiss = onDismissBackupDialogs,
            negativeText = "Cancelar",
            positiveText = "Desbloquear",
            onPositive = {
                onDecryptBackup(state.pendingEncryptedBackup, decPass.trim())
            }
        ) {
            PillOutlinedInput(
                value = decPass,
                onValueChange = { decPass = it },
                placeholder = "Senha do backup",
                isPassword = true
            )
        }
    }

    if (state.pendingImportedNetworks != null) {
        val list = state.pendingImportedNetworks
        ThemedBorderedDialog(
            title = "Importar ${list.size} redes",
            centerTitle = false,
            darkTheme = state.darkTheme,
            onLockNow = {
                onDismissBackupDialogs()
                onLockNow()
            },
            onDismiss = onDismissBackupDialogs,
            negativeText = "Substituir tudo",
            onNegative = { onApplyImportedNetworks(list, true) },
            positiveText = "Mesclar",
            onPositive = { onApplyImportedNetworks(list, false) }
        ) {
            Text(
                text = "Como deseja importar as redes do backup?",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }

    if (showSecuritySettings) {
        SecuritySettingsDialog(
            darkTheme = state.darkTheme,
            flagSecure = state.flagSecure,
            autoLockTimeout = state.autoLockTimeout,
            onLockNow = {
                showSecuritySettings = false
                onLockNow()
            },
            onToggleFlagSecure = onSetFlagSecure,
            onSelectTimeout = onSetAutoLockTimeout,
            onDismiss = { showSecuritySettings = false }
        )
    }

    if (showChangePassDialog) {
        ChangePasswordDialog(
            darkTheme = state.darkTheme,
            onLockNow = {
                showChangePassDialog = false
                onLockNow()
            },
            onOpenSecuritySettings = {
                showChangePassDialog = false
                showSecuritySettings = true
            },
            onChangePassword = onChangePassword,
            onDismiss = { showChangePassDialog = false }
        )
    }

    if (showColorsDialog) {
        ColorsScreenDialog(
            config = state.themeConfig,
            onApplyPreset = onApplyThemePreset,
            onUpdateConfig = onUpdateThemeConfig,
            onDismiss = { showColorsDialog = false }
        )
    }

    if (showSupportDialog) {
        SupportScreenDialog(onDismiss = { showSupportDialog = false })
    }

    if (showAboutDialog) {
        AboutScreenDialog(
            autoCheckUpdates = state.autoCheckUpdates,
            onToggleAutoCheckUpdates = onSetAutoCheckUpdates,
            onDismiss = { showAboutDialog = false }
        )
    }
}

@Composable
private fun CircleOutlinedIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun HighlightedLockButton(
    darkTheme: Boolean,
    size: Dp,
    onClick: () -> Unit
) {
    val bgColor = LocalWifiLockColor.current
    val isLightBg = (bgColor.red * 0.299f + bgColor.green * 0.587f + bgColor.blue * 0.114f) > 0.58f
    val borderColor = if (isLightBg) Color(0xFFFFEE58) else MaterialTheme.colorScheme.primary
    val iconTint = if (isLightBg) Color(0xFF121823) else Color.White

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Bloquear aplicativo imediatamente",
                tint = iconTint,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
private fun DialogHeaderWithLock(
    title: String,
    centerTitle: Boolean,
    darkTheme: Boolean,
    onLockNow: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Text(
            text = title,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(
                    start = if (centerTitle) 34.dp else 0.dp,
                    end = 36.dp
                )
        )
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            HighlightedLockButton(darkTheme = darkTheme, size = 28.dp, onClick = onLockNow)
        }
    }
}

@Composable
private fun PillActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PillOutlinedInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedContainerColor = MaterialTheme.colorScheme.background
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun OptionListPillDialog(
    title: String,
    darkTheme: Boolean,
    options: List<String>,
    onLockNow: () -> Unit,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 16.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                DialogHeaderWithLock(
                    title = title,
                    centerTitle = true,
                    darkTheme = darkTheme,
                    onLockNow = onLockNow
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEachIndexed { index, label ->
                        PillActionButton(text = label, onClick = { onSelect(index) })
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Cancelar",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemedBorderedDialog(
    title: String,
    centerTitle: Boolean,
    darkTheme: Boolean,
    onLockNow: () -> Unit,
    onDismiss: () -> Unit,
    negativeText: String? = null,
    onNegative: (() -> Unit)? = null,
    positiveText: String,
    onPositive: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                DialogHeaderWithLock(
                    title = title,
                    centerTitle = centerTitle,
                    darkTheme = darkTheme,
                    onLockNow = onLockNow
                )
                content()
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (negativeText != null) {
                        TextButton(
                            onClick = { onNegative?.invoke() ?: onDismiss() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = negativeText,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 15.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        )
                    }
                    TextButton(
                        onClick = onPositive,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = positiveText,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkDetailView(
    darkTheme: Boolean,
    network: WifiNetwork,
    onCopyPassword: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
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
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = {}, label = { Text(network.security.label) })
                    if (network.hidden) {
                        AssistChip(onClick = {}, label = { Text("Rede Oculta") })
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopyPassword() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Senha (toque para copiar)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                    contentDescription = "Mostrar/Ocultar",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = onCopyPassword) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copiar",
                                tint = MaterialTheme.colorScheme.primary
                            )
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
                    PillMiniActionButton("Compartilhar", onShare, Modifier.weight(1f))
                    PillMiniActionButton("Editar", onEdit, Modifier.weight(1f))
                    PillMiniActionButton("Excluir", onDelete, Modifier.weight(1f))
                }

                PillActionButton(text = "Voltar", onClick = onBack)
            }
        }
    }
}

@Composable
private fun PillMiniActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
        modifier = modifier.height(40.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun NetworkFormDialog(
    initial: WifiNetwork?,
    title: String,
    darkTheme: Boolean,
    onLockNow: () -> Unit,
    onConfirm: (String, WifiSecurity, String, Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    var ssid by remember { mutableStateOf(initial?.ssid ?: "") }
    var password by remember { mutableStateOf(initial?.password ?: "") }
    var security by remember { mutableStateOf(initial?.security ?: WifiSecurity.WPA_WPA2) }
    var hidden by remember { mutableStateOf(initial?.hidden ?: false) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ThemedBorderedDialog(
        title = title,
        centerTitle = false,
        darkTheme = darkTheme,
        onLockNow = onLockNow,
        onDismiss = onDismiss,
        negativeText = "Cancelar",
        positiveText = "Salvar",
        onPositive = {
            if (ssid.trim().isEmpty()) {
                errorText = "Informe o nome da rede (SSID)."
            } else {
                onConfirm(ssid.trim(), security, password, hidden, notes)
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillOutlinedInput(
                value = ssid,
                onValueChange = { ssid = it; errorText = null },
                placeholder = "Nome da rede (SSID)"
            )

            if (security != WifiSecurity.OPEN) {
                PillOutlinedInput(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Senha"
                )
            }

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
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            PillOutlinedInput(
                value = notes,
                onValueChange = { notes = it },
                placeholder = "Observações (opcional)"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Rede oculta (Hidden SSID)", style = MaterialTheme.typography.bodySmall)
                Switch(checked = hidden, onCheckedChange = { hidden = it })
            }

            if (errorText != null) {
                Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AllNetworksTableDialog(
    networks: List<WifiNetwork>,
    darkTheme: Boolean,
    onLockNow: () -> Unit,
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
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(600.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)) {
                DialogHeaderWithLock(
                    title = "Todas as redes (${networks.size})",
                    centerTitle = true,
                    darkTheme = darkTheme,
                    onLockNow = onLockNow
                )

                // Cabeçalho da tabela: Rede (SSID) | Senha | Olho Mestre
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rede (SSID)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1.3f)
                    )
                    Text(
                        text = "Senha",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1.1f)
                    )
                    Box(
                        modifier = Modifier.width(92.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        TableActionCircle(
                            active = revealAll,
                            onClick = { revealAll = !revealAll }
                        ) {
                            Icon(
                                imageVector = if (revealAll) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Exibir ou ocultar todas as senhas",
                                tint = if (revealAll) {
                                    if (darkTheme) Color(0xFF121823) else Color.White
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(networks, key = { _, item -> item.id }) { index, net ->
                        val rowRevealed = revealedIds[net.id] == true
                        val isVisible = revealAll || rowRevealed
                        val rowBg = if (index % 2 == 0) {
                            MaterialTheme.colorScheme.background
                        } else {
                            MaterialTheme.colorScheme.surface
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(rowBg)
                                .clickable { onSelect(net) }
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = net.ssid,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .padding(end = 4.dp)
                            )
                            Text(
                                text = when {
                                    net.password.isEmpty() -> "(sem senha)"
                                    isVisible -> net.password
                                    else -> "••••••••"
                                },
                                fontSize = 12.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .padding(end = 4.dp)
                            )
                            Row(
                                modifier = Modifier.width(92.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TableActionCircle(
                                    active = rowRevealed,
                                    onClick = { revealedIds[net.id] = !rowRevealed }
                                ) {
                                    Icon(
                                        imageVector = if (isVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Mostrar ou ocultar senha",
                                        tint = if (rowRevealed) {
                                            if (darkTheme) Color(0xFF121823) else Color.White
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                TableActionCircle(
                                    active = false,
                                    onClick = { onEdit(net) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Editar rede",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                TableActionCircle(
                                    active = false,
                                    onClick = { onDelete(net) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Excluir rede",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Fechar",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TableActionCircle(
    active: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.size(27.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun SecuritySettingsDialog(
    darkTheme: Boolean,
    flagSecure: Boolean,
    autoLockTimeout: AutoLockTimeout,
    onLockNow: () -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onSelectTimeout: (AutoLockTimeout) -> Unit,
    onDismiss: () -> Unit
) {
    ThemedBorderedDialog(
        title = "Segurança & Auto-Bloqueio",
        centerTitle = false,
        darkTheme = darkTheme,
        onLockNow = onLockNow,
        onDismiss = onDismiss,
        positiveText = "Concluir",
        onPositive = onDismiss
    ) {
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
            Text("Auto-bloqueio em segundo plano", fontWeight = FontWeight.SemiBold)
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
    }
}

@Composable
private fun ChangePasswordDialog(
    darkTheme: Boolean,
    onLockNow: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onChangePassword: (String, String) -> Boolean,
    onDismiss: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ThemedBorderedDialog(
        title = "Alterar senha",
        centerTitle = false,
        darkTheme = darkTheme,
        onLockNow = onLockNow,
        onDismiss = onDismiss,
        negativeText = "Cancelar",
        positiveText = "Salvar",
        onPositive = {
            val n = next.trim()
            val c = confirm.trim()
            when {
                n.length < 4 -> error = "A nova senha deve ter pelo menos 4 caracteres."
                n != c -> error = "A confirmação não confere."
                !onChangePassword(current.trim(), n) -> error = "Senha atual incorreta."
                else -> onDismiss()
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillOutlinedInput(
                value = current,
                onValueChange = { current = it; error = null },
                placeholder = "Senha atual",
                isPassword = true
            )
            PillOutlinedInput(
                value = next,
                onValueChange = { next = it; error = null },
                placeholder = "Nova senha (mín. 4 caracteres)",
                isPassword = true
            )
            PillOutlinedInput(
                value = confirm,
                onValueChange = { confirm = it; error = null },
                placeholder = "Confirmar nova senha",
                isPassword = true
            )
            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onOpenSecuritySettings) {
                Text("Configurar bloqueio automático e FLAG_SECURE")
            }
        }
    }
}
