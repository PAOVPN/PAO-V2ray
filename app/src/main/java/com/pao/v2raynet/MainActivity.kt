package com.pao.v2raynet

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.pao.v2raynet.core.CrashReporter
import com.pao.v2raynet.core.DeviceIdManager
import com.pao.v2raynet.core.LogEntry
import com.pao.v2raynet.core.SlowDnsTunnelManager
import com.pao.v2raynet.core.TunnelState
import com.pao.v2raynet.core.VpnRuntimeState
import com.pao.v2raynet.data.ServerNode
import com.pao.v2raynet.data.ServerRepository
import com.pao.v2raynet.data.VipImportResult
import com.pao.v2raynet.data.VpnProtocol
import com.pao.v2raynet.service.PaoVpnService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

private val BgDeep = Color(0xFF0B1015)
private val DrawerBg = Color(0xFF0D1520)
private val CardSurface = Color(0xFF131B24)
private val CardElevated = Color(0xFF18222D)
private val BorderSubtle = Color(0xFF1F2B38)
private val NeonGreen = Color(0xFF00E676)
private val AdminGold = Color(0xFFFFB300)
private val DisconnectedRed = Color(0xFFFF3B30)
private val ConnectingYellow = Color(0xFFFFD60A)
private val CyanBadge = Color(0xFF00B8D4)
private val LockBlue = Color(0xFF2979FF)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextSecondary = Color(0xFF94A3B8)
private val TextMuted = Color(0xFF64748B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            PaoV2RayTheme {
                PaoV2RayApp()
            }
        }
    }
}

@Composable
fun PaoV2RayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = NeonGreen,
            secondary = CyanBadge,
            background = BgDeep,
            surface = CardSurface,
            onPrimary = BgDeep,
            onSecondary = BgDeep,
            onBackground = TextPrimary,
            onSurface = TextPrimary
        ),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaoV2RayApp() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val gson = remember { Gson() }
    val repository = remember { ServerRepository(context) }
    val initialBundle = remember { repository.loadCachedBundle() }

    val tunnelState by VpnRuntimeState.tunnelState.collectAsState()
    val traffic by VpnRuntimeState.traffic.collectAsState()
    val logs by VpnRuntimeState.logs.collectAsState()

    var servers by remember { mutableStateOf(initialBundle.servers) }
    var selectedServer by remember {
        val savedId = repository.getSelectedServerId()
        mutableStateOf<ServerNode?>(
            initialBundle.servers.firstOrNull { it.id == savedId }
                ?: initialBundle.servers.firstOrNull()
        )
    }
    var announcementVersion by remember {
        mutableStateOf(initialBundle.version.ifBlank { ServerRepository.DEFAULT_VERSION })
    }
    var announcementText by remember { mutableStateOf(initialBundle.announcement) }
    var lastSyncedLabel by remember {
        mutableStateOf(
            initialBundle.updatedAt.ifBlank { repository.getLastSyncedLabel() }
        )
    }

    var isUpdatingServers by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var isDisconnecting by remember { mutableStateOf(false) }
    var measuredLatencyMs by remember { mutableStateOf(0) }

    val restoredCrash = remember { CrashReporter.restorePendingCrashToLog(context) }

    val deviceId = remember { DeviceIdManager.getDeviceId(context) }
    var isAdminMode by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var isServerListExpanded by remember { mutableStateOf(false) }
    var showCustomServerDialog by remember { mutableStateOf(false) }
    var customDialogInitialTab by remember { mutableStateOf(0) } // 0 = Link/File, 1 = Manual Config
    var editingCustomServer by remember { mutableStateOf<ServerNode?>(null) }
    var showSplitTunnelDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showAdminUnlockDialog by remember { mutableStateOf(false) }
    var showImportVipDialog by remember { mutableStateOf(false) }
    var showExportVipDialog by remember { mutableStateOf(false) }
    var exportTargetServer by remember { mutableStateOf<ServerNode?>(null) }
    var showDeveloperLogsDialog by remember { mutableStateOf(false) }
    var adminTapCount by remember { mutableStateOf(0) }
    var lastAdminTapMs by remember { mutableStateOf(0L) }

    var bypassLan by remember { mutableStateOf(true) }
    var muxEnabled by remember { mutableStateOf(false) }
    var wakeLockEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(tunnelState) {
        if (tunnelState == TunnelState.DISCONNECTED) {
            isDisconnecting = false
        }
    }

    LaunchedEffect(selectedServer?.id, tunnelState) {
        val node = selectedServer
        if (node == null) {
            measuredLatencyMs = 0
        } else {
            val measured = ServerRepository.measureServerLatencyMs(node)
            measuredLatencyMs = if (measured > 0) measured else node.pingMs
        }
    }

    LaunchedEffect(restoredCrash) {
        if (restoredCrash && isAdminMode) {
            showDeveloperLogsDialog = true
        }
    }

    fun registerSecretAdminTap() {
        val now = System.currentTimeMillis()
        val next = if (now - lastAdminTapMs <= 1600L) adminTapCount + 1 else 1
        lastAdminTapMs = now
        if (next >= 5) {
            adminTapCount = 0
            if (isAdminMode) {
                Toast.makeText(context, "Admin Mode already unlocked", Toast.LENGTH_SHORT).show()
            } else {
                showAdminUnlockDialog = true
            }
        } else {
            adminTapCount = next
        }
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "No browser app found to open link", Toast.LENGTH_SHORT).show()
        }
    }

    fun startVpnService() {
        val target = selectedServer
        if (target == null) {
            VpnRuntimeState.appendLog("WARN", "No server selected. Import a VIP Config or tap Update Servers.")
            isServerListExpanded = true
            return
        }
        val expiry = target.expiresAt?.trim()?.takeIf { it.isNotBlank() }
        if (expiry != null && ServerRepository.isDateExpired(expiry)) {
            VpnRuntimeState.appendLog("WARN", "VIP Config expired on $expiry")
            Toast.makeText(context, "This VIP Config expired on $expiry", Toast.LENGTH_LONG).show()
            return
        }
        isDisconnecting = false
        try {
            val intent = Intent(context, PaoVpnService::class.java).apply {
                action = PaoVpnService.ACTION_START
                putExtra(PaoVpnService.EXTRA_SERVER_JSON, gson.toJson(target))
                putExtra(PaoVpnService.EXTRA_BYPASS_LAN, bypassLan)
                putExtra(PaoVpnService.EXTRA_MUX_ENABLED, muxEnabled)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (t: Throwable) {
            VpnRuntimeState.appendLog(
                "WARN",
                "Failed to launch VPN service (${t.javaClass.simpleName}): ${t.message}"
            )
        }
    }

    fun stopVpnService() {
        isDisconnecting = true
        try {
            val intent = Intent(context, PaoVpnService::class.java).apply {
                action = PaoVpnService.ACTION_STOP
            }
            context.startService(intent)
        } catch (t: Throwable) {
            isDisconnecting = false
            VpnRuntimeState.appendLog(
                "WARN",
                "Failed to stop VPN service (${t.javaClass.simpleName}): ${t.message}"
            )
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startVpnService()
        } else {
            VpnRuntimeState.appendLog("WARN", "Android VPN permission denied by user")
        }
    }

    fun performOnlineServerUpdate(silentOnFailure: Boolean = false) {
        if (isUpdatingServers) return
        val urlToFetch = ServerRepository.DEFAULT_GITHUB_RAW_URL
        scope.launch {
            isUpdatingServers = true
            updateStatusMessage = "Fetching GitHub server list..."
            VpnRuntimeState.appendLog("INFO", "Fetching subscription: $urlToFetch")

            val result = repository.fetchOnlineServers(urlToFetch)
            result.onSuccess { bundle ->
                servers = bundle.servers
                announcementVersion = bundle.version.ifBlank { ServerRepository.DEFAULT_VERSION }
                announcementText = bundle.announcement
                val syncedStamp = bundle.updatedAt.ifBlank { ServerRepository.formatSyncTimestamp() }
                lastSyncedLabel = syncedStamp
                val currentId = selectedServer?.id
                val nextSelected = bundle.servers.firstOrNull { it.id == currentId }
                    ?: bundle.servers.firstOrNull()
                selectedServer = nextSelected
                repository.setSelectedServerId(nextSelected?.id)
                updateStatusMessage = "Synced $syncedStamp (${bundle.servers.size} servers)"
                Toast.makeText(
                    context,
                    "Updated ${bundle.servers.size} server(s) • Synced $syncedStamp",
                    Toast.LENGTH_SHORT
                ).show()
                VpnRuntimeState.appendLog(
                    "OK",
                    "Subscription synced: ${bundle.servers.size} nodes (${bundle.version}) at $syncedStamp"
                )
            }.onFailure { err ->
                val reason = err.localizedMessage ?: "Network unavailable"
                updateStatusMessage = "Update failed • $reason"
                Toast.makeText(context, "Update failed: $reason", Toast.LENGTH_SHORT).show()
                if (!silentOnFailure) {
                    VpnRuntimeState.appendLog("WARN", "Subscription update failed: $reason")
                }
            }
            isUpdatingServers = false
        }
    }

    fun toggleVpnConnection() {
        when (tunnelState) {
            TunnelState.DISCONNECTED -> {
                val target = selectedServer
                if (target == null) {
                    VpnRuntimeState.appendLog("WARN", "Server list is empty. Import a VIP Config or tap Update Servers.")
                    isServerListExpanded = true
                    return
                }
                val expiry = target.expiresAt?.trim()?.takeIf { it.isNotBlank() }
                if (expiry != null && ServerRepository.isDateExpired(expiry)) {
                    VpnRuntimeState.appendLog("WARN", "VIP Config expired on $expiry")
                    Toast.makeText(context, "This VIP Config expired on $expiry", Toast.LENGTH_LONG).show()
                    return
                }
                val prepareIntent = VpnService.prepare(context)
                if (prepareIntent != null) {
                    vpnPermissionLauncher.launch(prepareIntent)
                } else {
                    startVpnService()
                }
            }
            TunnelState.CONNECTING, TunnelState.CONNECTED -> {
                stopVpnService()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            PaoNavigationDrawerSheet(
                isAdminMode = isAdminMode,
                deviceId = deviceId,
                onSecretLogoTap = { registerSecretAdminTap() },
                onSecretVersionTap = { registerSecretAdminTap() },
                onImportVip = {
                    scope.launch { drawerState.close() }
                    showImportVipDialog = true
                },
                onAddCustomServer = {
                    scope.launch { drawerState.close() }
                    editingCustomServer = null
                    customDialogInitialTab = 1
                    showCustomServerDialog = true
                },
                onExportVip = {
                    scope.launch { drawerState.close() }
                    exportTargetServer = selectedServer ?: servers.firstOrNull()
                    showExportVipDialog = true
                },
                onCopyDeviceId = {
                    DeviceIdManager.copyDeviceId(context)
                },
                onDeveloperLogs = {
                    scope.launch { drawerState.close() }
                    showDeveloperLogsDialog = true
                },
                onLockAdminMode = {
                    isAdminMode = false
                    scope.launch { drawerState.close() }
                    Toast.makeText(context, "Admin Mode locked", Toast.LENGTH_SHORT).show()
                },
                onSettings = {
                    scope.launch { drawerState.close() }
                    showSettingsDialog = true
                },
                onSplitTunneling = {
                    scope.launch { drawerState.close() }
                    showSplitTunnelDialog = true
                },
                onCheckUpdates = {
                    scope.launch { drawerState.close() }
                    showUpdateDialog = true
                    performOnlineServerUpdate()
                },
                onOpenTelegram = {
                    scope.launch { drawerState.close() }
                    openExternalUrl("https://t.me/HiInternets")
                },
                onOpenFacebook = {
                    scope.launch { drawerState.close() }
                    openExternalUrl("https://www.facebook.com/HiInternets")
                }
            )
        }
    ) {
        Scaffold(
            containerColor = BgDeep,
            topBar = {
                TopHeaderBar(
                    isAdminMode = isAdminMode,
                    isUpdating = isUpdatingServers,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onUpdateServers = { performOnlineServerUpdate() }
                )
            },
            bottomBar = {
                BottomThreeColumnStatsRow(
                    speedUpBps = traffic.speedUpBps,
                    totalUpBytes = traffic.totalUpBytes,
                    speedDownBps = traffic.speedDownBps,
                    totalDownBytes = traffic.totalDownBytes,
                    latencyMs = measuredLatencyMs,
                    protocolBadge = selectedServer?.protocol?.shortBadge ?: "--"
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                AnnouncementBar(
                    versionBadge = announcementVersion,
                    text = announcementText,
                    isUpdating = isUpdatingServers
                )

                Spacer(modifier = Modifier.height(14.dp))

                ServerNodeSelectorSection(
                    servers = servers,
                    selectedServer = selectedServer,
                    lastSyncedLabel = lastSyncedLabel,
                    latencyMs = measuredLatencyMs,
                    isAdminMode = isAdminMode,
                    isExpanded = isServerListExpanded,
                    onToggleExpand = { isServerListExpanded = !isServerListExpanded },
                    onAddServer = {
                        editingCustomServer = null
                        customDialogInitialTab = 0
                        showCustomServerDialog = true
                    },
                    onExportServer = { node ->
                        exportTargetServer = node
                        showExportVipDialog = true
                    },
                    onEditServer = { node ->
                        editingCustomServer = node
                        customDialogInitialTab = 1
                        showCustomServerDialog = true
                    },
                    onDeleteServer = { node ->
                        repository.deleteCustomServer(node.id)
                        val merged = repository.getMergedServers()
                        servers = merged
                        if (selectedServer?.id == node.id) {
                            if (tunnelState != TunnelState.DISCONNECTED) {
                                stopVpnService()
                            }
                            val nextNode = merged.firstOrNull()
                            selectedServer = nextNode
                            repository.setSelectedServerId(nextNode?.id)
                        }
                        VpnRuntimeState.appendLog("WARN", "Deleted custom server: ${node.name}")
                    },
                    onSelectServer = { node ->
                        selectedServer = node
                        repository.setSelectedServerId(node.id)
                        isServerListExpanded = false
                        VpnRuntimeState.appendLog(
                            "INFO",
                            if (!isAdminMode && node.isProtected) {
                                "Selected protected VIP node: ${node.name}"
                            } else {
                                "Selected node: ${node.name} (${node.protocol.displayName} :${node.port})"
                            }
                        )
                        if (tunnelState != TunnelState.DISCONNECTED) {
                            stopVpnService()
                        }
                    }
                )

                val activeExpiry = selectedServer?.expiresAt?.trim()?.takeIf { it.isNotBlank() }
                if (activeExpiry != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    VipExpirationBanner(expiresAt = activeExpiry)
                }

                Spacer(modifier = Modifier.height(10.dp))

                PowerButtonSection(
                    tunnelState = tunnelState,
                    isDisconnecting = isDisconnecting,
                    selectedServerName = selectedServer?.name,
                    onClick = { toggleVpnConnection() }
                )

                Spacer(modifier = Modifier.height(10.dp))

                RomanticProposalSceneCard()

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showCustomServerDialog && isAdminMode) {
        AddImportServerBottomSheet(
            initialTab = customDialogInitialTab,
            editingNode = editingCustomServer,
            activeNodeForExport = selectedServer,
            onDismiss = {
                showCustomServerDialog = false
                editingCustomServer = null
            },
            onSaveServers = { nodesToSave ->
                if (nodesToSave.size == 1) {
                    repository.saveCustomServer(nodesToSave.first())
                } else {
                    repository.saveCustomServersBatch(nodesToSave)
                }
                val merged = repository.getMergedServers()
                servers = merged
                val newest = nodesToSave.first()
                val activeNode = merged.firstOrNull { it.id == newest.id } ?: newest
                selectedServer = activeNode
                repository.setSelectedServerId(activeNode.id)
                showCustomServerDialog = false
                editingCustomServer = null
                VpnRuntimeState.appendLog(
                    "OK",
                    if (nodesToSave.size == 1) {
                        "Saved custom ${activeNode.protocol.displayName} server: ${activeNode.name}"
                    } else {
                        "Imported ${nodesToSave.size} custom servers • Active: ${activeNode.name}"
                    }
                )
            }
        )
    }

    if (showAdminUnlockDialog) {
        AdminUnlockDialog(
            onDismiss = { showAdminUnlockDialog = false },
            onUnlocked = {
                isAdminMode = true
                showAdminUnlockDialog = false
                Toast.makeText(context, "Admin Mode unlocked", Toast.LENGTH_SHORT).show()
                VpnRuntimeState.appendLog("OK", "Admin Mode unlocked")
            }
        )
    }

    if (showImportVipDialog) {
        ImportVipConfigDialog(
            deviceId = deviceId,
            onCopyDeviceId = { DeviceIdManager.copyDeviceId(context) },
            onDismiss = { showImportVipDialog = false },
            onImported = { importResult ->
                repository.saveCustomServersBatch(importResult.servers)
                val merged = repository.getMergedServers()
                servers = merged
                val firstNode = merged.firstOrNull { it.id == importResult.servers.first().id }
                    ?: importResult.servers.first()
                selectedServer = firstNode
                repository.setSelectedServerId(firstNode.id)
                showImportVipDialog = false
                Toast.makeText(
                    context,
                    "Imported ${importResult.servers.size} VIP server(s)",
                    Toast.LENGTH_SHORT
                ).show()
                VpnRuntimeState.appendLog(
                    "OK",
                    "Imported ${importResult.servers.size} encrypted VIP config(s)"
                )
            }
        )
    }

    if (showExportVipDialog) {
        ExportVipConfigDialog(
            servers = servers,
            targetServer = exportTargetServer ?: selectedServer ?: servers.firstOrNull(),
            onDismiss = { showExportVipDialog = false }
        )
    }

    if (showDeveloperLogsDialog && isAdminMode) {
        DeveloperLogsDialog(
            logs = logs,
            onClear = { VpnRuntimeState.clearLogs() },
            onDismiss = { showDeveloperLogsDialog = false }
        )
    }

    if (showSplitTunnelDialog) {
        SplitTunnelingDialog(onDismiss = { showSplitTunnelDialog = false })
    }

    if (showSettingsDialog) {
        SettingsDialog(
            isAdminMode = isAdminMode,
            announcementText = announcementText,
            isUpdating = isUpdatingServers,
            updateStatusMessage = updateStatusMessage,
            bypassLan = bypassLan,
            muxEnabled = muxEnabled,
            wakeLockEnabled = wakeLockEnabled,
            onAnnouncementSave = { nextAnnouncement ->
                if (nextAnnouncement.isNotBlank()) {
                    announcementText = nextAnnouncement.trim()
                }
            },
            onUpdateNow = { performOnlineServerUpdate() },
            onBypassLanChange = { bypassLan = it },
            onMuxChange = { muxEnabled = it },
            onWakeLockChange = { wakeLockEnabled = it },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showUpdateDialog) {
        OnlineUpdateDialog(
            title = "Online Server Update",
            isUpdating = isUpdatingServers,
            statusMessage = updateStatusMessage,
            nodeCount = servers.size,
            onFetchNow = { performOnlineServerUpdate() },
            onDismiss = { showUpdateDialog = false }
        )
    }
}

@Composable
fun PaoNavigationDrawerSheet(
    isAdminMode: Boolean,
    deviceId: String,
    onSecretLogoTap: () -> Unit,
    onSecretVersionTap: () -> Unit,
    onImportVip: () -> Unit,
    onAddCustomServer: () -> Unit,
    onExportVip: () -> Unit,
    onCopyDeviceId: () -> Unit,
    onDeveloperLogs: () -> Unit,
    onLockAdminMode: () -> Unit,
    onSettings: () -> Unit,
    onSplitTunneling: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenTelegram: () -> Unit,
    onOpenFacebook: () -> Unit
) {
    val accent = if (isAdminMode) AdminGold else NeonGreen

    ModalDrawerSheet(
        drawerContainerColor = DrawerBg,
        drawerContentColor = TextPrimary,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onSecretLogoTap),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "PAO VPN Logo",
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "PAO VPN",
                            color = TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (isAdminMode) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AdminGold.copy(alpha = 0.18f))
                                    .border(1.dp, AdminGold.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "ADMIN",
                                    color = AdminGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Virtual private network",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DrawerSectionLabel("VIP CONFIG & TOOLS")

                DrawerActionRow(
                    icon = Icons.Rounded.Download,
                    title = "Import VIP Config",
                    iconTint = accent,
                    onClick = onImportVip
                )

                if (isAdminMode) {
                    DrawerActionRow(
                        icon = Icons.Rounded.Add,
                        title = "Add Custom Server",
                        iconTint = AdminGold,
                        onClick = onAddCustomServer
                    )
                    DrawerActionRow(
                        icon = Icons.Rounded.UploadFile,
                        title = "Export VIP Config",
                        iconTint = AdminGold,
                        onClick = onExportVip
                    )
                }

                DrawerActionRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = "My Device ID",
                    iconTint = accent,
                    badgeText = deviceId,
                    badgeColor = accent,
                    onClick = onCopyDeviceId
                )

                if (isAdminMode) {
                    DrawerActionRow(
                        icon = Icons.Rounded.Terminal,
                        title = "Developer Logs",
                        iconTint = AdminGold,
                        onClick = onDeveloperLogs
                    )
                    DrawerActionRow(
                        icon = Icons.Rounded.LockOpen,
                        title = "Lock Admin Mode",
                        iconTint = AdminGold,
                        onClick = onLockAdminMode
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                DrawerSectionLabel("APP & UPDATES")

                DrawerActionRow(
                    icon = Icons.Rounded.Tune,
                    title = "Split Tunneling",
                    iconTint = accent,
                    onClick = onSplitTunneling
                )
                DrawerActionRow(
                    icon = Icons.Rounded.Settings,
                    title = "Settings",
                    iconTint = TextSecondary,
                    onClick = onSettings
                )
                DrawerActionRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Check Updates",
                    iconTint = CyanBadge,
                    onClick = onCheckUpdates
                )

                Spacer(modifier = Modifier.height(10.dp))
                DrawerSectionLabel("COMMUNITY & SUPPORT")

                DrawerActionRow(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    title = "Telegram",
                    iconTint = Color(0xFF29B6F6),
                    badgeText = "@HiInternets",
                    badgeColor = TextSecondary,
                    onClick = onOpenTelegram
                )
                DrawerActionRow(
                    icon = Icons.Rounded.Public,
                    title = "Facebook",
                    iconTint = Color(0xFF448AFF),
                    badgeText = "HiInternets",
                    badgeColor = TextSecondary,
                    onClick = onOpenFacebook
                )
            }

            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onSecretVersionTap)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Version 1.0",
                    color = if (isAdminMode) AdminGold else TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(title: String) {
    Text(
        text = title,
        color = TextMuted,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerActionRow(
    icon: ImageVector,
    title: String,
    iconTint: Color,
    badgeText: String? = null,
    badgeColor: Color = TextSecondary,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badgeText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.12f))
                        .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
fun TopHeaderBar(
    isAdminMode: Boolean,
    isUpdating: Boolean,
    onOpenDrawer: () -> Unit,
    onUpdateServers: () -> Unit
) {
    val accent = if (isAdminMode) AdminGold else NeonGreen

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgDeep)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open Navigation Drawer",
                    tint = if (isAdminMode) AdminGold else TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "PAO V2Ray NET",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isAdminMode) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AdminGold.copy(alpha = 0.18f))
                                .border(1.dp, AdminGold.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ADMIN",
                                color = AdminGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "Xray • SSH • SlowDNS",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(enabled = !isUpdating, onClick = onUpdateServers),
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        color = accent,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Update Servers",
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = if (isUpdating) "Syncing..." else "Update Servers",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AnnouncementBar(
    versionBadge: String,
    text: String,
    isUpdating: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NeonGreen)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = versionBadge.ifBlank { ServerRepository.DEFAULT_VERSION },
                        color = BgDeep,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = "Announcement",
                    tint = NeonGreen,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = text,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .basicMarquee(iterations = Int.MAX_VALUE)
                )
            }
            if (isUpdating) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = NeonGreen,
                    trackColor = BorderSubtle
                )
            }
        }
    }
}

@Composable
private fun CountryFlagBadge(
    serverName: String,
    serverHost: String,
    explicitCode: String?,
    sizeDp: Int = 42
) {
    val resolvedCode = ServerRepository.detectCountryCode(serverName, serverHost, explicitCode)
    val flagEmoji = ServerRepository.countryCodeToFlagEmoji(resolvedCode)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(CardElevated)
            .border(1.dp, BorderSubtle, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = flagEmoji,
            fontSize = (sizeDp * 0.52f).sp,
            textAlign = TextAlign.Center
        )
    }
}

private fun maskedNodeSubtitle(server: ServerNode): String {
    return if (server.protocol == VpnProtocol.SLOWDNS) {
        "SlowDNS • Protected Config"
    } else {
        "V2Ray • Protected"
    }
}

@Composable
fun VipExpirationBanner(expiresAt: String) {
    var nowMillis by remember(expiresAt) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expiresAt) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val status = ServerRepository.formatVipExpirationCountdown(expiresAt, nowMillis) ?: return
    val accentColor = if (status.isExpired) DisconnectedRed else NeonGreen
    val containerColor = if (status.isExpired) Color(0xFF280D11) else Color(0xFF0A2417)
    val bannerShape = RoundedCornerShape(14.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = bannerShape,
                ambientColor = accentColor.copy(alpha = 0.65f),
                spotColor = accentColor.copy(alpha = 0.65f)
            ),
        shape = bannerShape,
        color = containerColor,
        border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = "VIP Expiration",
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = status.text,
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ServerNodeSelectorSection(
    servers: List<ServerNode>,
    selectedServer: ServerNode?,
    lastSyncedLabel: String,
    latencyMs: Int,
    isAdminMode: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddServer: () -> Unit,
    onExportServer: (ServerNode) -> Unit,
    onEditServer: (ServerNode) -> Unit,
    onDeleteServer: (ServerNode) -> Unit,
    onSelectServer: (ServerNode) -> Unit
) {
    var activeFilter by remember { mutableStateOf<VpnProtocol?>(null) }
    val filteredServers = remember(servers, activeFilter) {
        if (activeFilter == null) servers else servers.filter { it.protocol == activeFilter }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Header row: SERVER NODE (count) + Synced <date>
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SERVER NODE (${servers.size})",
                color = CyanBadge,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
            Text(
                text = if (lastSyncedLabel.equals("Not synced", ignoreCase = true)) {
                    "Not synced"
                } else {
                    "Synced $lastSyncedLabel"
                },
                color = TextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Main Selector Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onToggleExpand),
            shape = RoundedCornerShape(16.dp),
            color = CardSurface,
            border = BorderStroke(
                width = if (isExpanded) 1.5.dp else 1.dp,
                color = if (isExpanded) NeonGreen.copy(alpha = 0.65f) else BorderSubtle
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedServer != null) {
                    CountryFlagBadge(
                        serverName = selectedServer.name,
                        serverHost = selectedServer.host,
                        explicitCode = selectedServer.countryCode,
                        sizeDp = 42
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CardElevated)
                            .border(1.dp, BorderSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = "No Server",
                            tint = CyanBadge,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = selectedServer?.name ?: "No Server Selected",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (selectedServer?.isProtected == true) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Protected Config",
                                tint = LockBlue,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (selectedServer == null) {
                            "Tap Update Servers or import VIP Config"
                        } else {
                            maskedNodeSubtitle(selectedServer)
                        },
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (selectedServer != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CyanBadge.copy(alpha = 0.12f))
                            .border(1.dp, CyanBadge.copy(alpha = 0.6f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = selectedServer.protocol.shortBadge,
                            color = CyanBadge,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    val signalColor = when {
                        latencyMs in 1..119 -> NeonGreen
                        latencyMs in 120..299 -> ConnectingYellow
                        latencyMs >= 300 -> DisconnectedRed
                        else -> TextSecondary
                    }
                    Icon(
                        imageVector = Icons.Rounded.SignalCellularAlt,
                        contentDescription = "Signal",
                        tint = signalColor,
                        modifier = Modifier.size(16.dp)
                    )
                    if (isAdminMode || !selectedServer.isProtected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { onExportServer(selectedServer) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Config",
                                tint = Color(0xFF22D3EE),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(NeonGreen.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isExpanded) {
                            Icons.Rounded.KeyboardArrowUp
                        } else {
                            Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = "Expand Server List",
                        tint = NeonGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Inline Expand/Collapse Dropdown List
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    // Admin Server Manager Controls (Visible only in Admin Mode)
                    if (isAdminMode) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onAddServer),
                            shape = RoundedCornerShape(10.dp),
                            color = AdminGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AdminGold.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add Server",
                                    tint = AdminGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Add / Import",
                                    color = AdminGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Protocol Filters
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChipButton(
                            label = "All",
                            selected = activeFilter == null,
                            onClick = { activeFilter = null }
                        )
                        VpnProtocol.entries.forEach { protocol ->
                            FilterChipButton(
                                label = protocol.shortBadge,
                                selected = activeFilter == protocol,
                                onClick = { activeFilter = protocol }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (filteredServers.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp, horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (servers.isEmpty()) "No Servers Loaded" else "No Matching Servers",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (servers.isEmpty()) {
                                    if (isAdminMode) {
                                        "Tap Add / Import above or Update Servers at top-right."
                                    } else {
                                        "Tap Update Servers at top-right or Import VIP Config from the menu."
                                    }
                                } else {
                                    "Switch protocol filter to All."
                                },
                                color = TextSecondary,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 250.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredServers, key = { it.id }) { node ->
                                val isSelected = selectedServer != null && node.id == selectedServer.id
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectServer(node) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) CardElevated else BgDeep,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) NeonGreen else BorderSubtle
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CountryFlagBadge(
                                            serverName = node.name,
                                            serverHost = node.host,
                                            explicitCode = node.countryCode,
                                            sizeDp = 36
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = node.name,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (node.isProtected) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = Icons.Rounded.Lock,
                                                        contentDescription = null,
                                                        tint = LockBlue,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = maskedNodeSubtitle(node),
                                                color = TextSecondary,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Column(horizontalAlignment = Alignment.End) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .background(CyanBadge.copy(alpha = 0.12f))
                                                        .border(1.dp, CyanBadge.copy(alpha = 0.6f), RoundedCornerShape(50))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = node.protocol.shortBadge,
                                                        color = CyanBadge,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.SignalCellularAlt,
                                                    contentDescription = "Signal",
                                                    tint = if (node.pingMs in 1..119) NeonGreen else CyanBadge,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }

                                            if (isAdminMode) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { onExportServer(node) },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Share,
                                                            contentDescription = "Export VIP Config",
                                                            tint = Color(0xFF22D3EE),
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onEditServer(node) },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Edit,
                                                            contentDescription = "Edit Server",
                                                            tint = CyanBadge,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    if (node.isCustom) {
                                                        IconButton(
                                                            onClick = { onDeleteServer(node) },
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.DeleteOutline,
                                                                contentDescription = "Delete Server",
                                                                tint = DisconnectedRed,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            } else if (!node.isProtected || isSelected) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (!node.isProtected) {
                                                        IconButton(
                                                            onClick = { onExportServer(node) },
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Share,
                                                                contentDescription = "Share Config",
                                                                tint = Color(0xFF22D3EE),
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "Selected",
                                                            tint = NeonGreen,
                                                            modifier = Modifier.size(14.dp)
                                                        )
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
    }
}

@Composable
fun PowerButtonSection(
    tunnelState: TunnelState,
    isDisconnecting: Boolean,
    selectedServerName: String?,
    onClick: () -> Unit
) {
    val accentColor by animateColorAsState(
        targetValue = when {
            isDisconnecting -> ConnectingYellow
            tunnelState == TunnelState.CONNECTED -> NeonGreen
            tunnelState == TunnelState.CONNECTING -> ConnectingYellow
            else -> DisconnectedRed
        },
        animationSpec = tween(350),
        label = "PowerAccent"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "RingPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (tunnelState == TunnelState.CONNECTING || isDisconnecting) 1.08f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )
    val sweepRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(1500)),
        label = "ConnectingSpin"
    )

    val buttonScale by animateFloatAsState(
        targetValue = if (tunnelState == TunnelState.CONNECTED) 1.03f else 1f,
        label = "ButtonScale"
    )

    val innerLabel = when {
        isDisconnecting -> "DISCONNECTING"
        tunnelState == TunnelState.CONNECTED -> "CONNECTED"
        tunnelState == TunnelState.CONNECTING -> "CONNECTING"
        else -> "CONNECT"
    }

    val statusPillText = when {
        isDisconnecting -> "• Disconnecting"
        tunnelState == TunnelState.CONNECTED -> "• Connected"
        tunnelState == TunnelState.CONNECTING -> "• Connecting..."
        else -> "• Not Connected"
    }

    val captionText = when {
        isDisconnecting -> "Closing tunnel • ${selectedServerName ?: "Active Server"}"
        tunnelState == TunnelState.CONNECTED -> "Connected • ${selectedServerName ?: "Active Server"}"
        tunnelState == TunnelState.CONNECTING -> "Connecting • ${selectedServerName ?: "Active Server"}"
        else -> "Ready • ${selectedServerName ?: "Select a Server"}"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(172.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(172.dp)
                    .scale(pulseScale)
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.28f),
                            accentColor.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension / 2f
                    )
                )
            }

            Canvas(
                modifier = Modifier
                    .size(146.dp)
                    .rotate(if (tunnelState == TunnelState.CONNECTING || isDisconnecting) sweepRotation else 0f)
            ) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.25f),
                    style = Stroke(width = 5.dp.toPx())
                )
                if (tunnelState == TunnelState.CONNECTING || isDisconnecting) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 110f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    drawCircle(
                        color = accentColor,
                        style = Stroke(width = 3.5.dp.toPx())
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(122.dp)
                    .scale(buttonScale)
                    .clip(CircleShape)
                    .clickable(onClick = onClick),
                shape = CircleShape,
                color = CardSurface,
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Power Toggle",
                        tint = accentColor,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = innerLabel,
                        color = TextPrimary,
                        fontSize = if (innerLabel.length > 10) 9.5.sp else 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accentColor.copy(alpha = 0.14f))
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Text(
                text = statusPillText,
                color = accentColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = captionText,
            color = TextSecondary,
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RomanticProposalSceneCard() {
    val infiniteTransition = rememberInfiniteTransition(label = "ProposalLoop")
    val t by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ProposalTimeline"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF111921),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    NeonGreen.copy(alpha = 0.28f),
                    CyanBadge.copy(alpha = 0.36f),
                    NeonGreen.copy(alpha = 0.28f)
                )
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val groundY = h * 0.84f

            // Smooth cross-fade at loop edges so restart feels seamless
            val fadeInAlpha = (t / 0.07f).coerceIn(0f, 1f)
            val fadeOutAlpha = ((1f - t) / 0.10f).coerceIn(0f, 1f)
            val sceneAlpha = (fadeInAlpha * fadeOutAlpha).coerceIn(0f, 1f)

            // Walk: 0.04..0.42 | Kneel: 0.42..0.56 | Propose + Hearts: 0.50..0.90
            val walkRaw = ((t - 0.04f) / 0.38f).coerceIn(0f, 1f)
            val walkProgress = smoothStep01(walkRaw)
            val kneelRaw = ((t - 0.42f) / 0.14f).coerceIn(0f, 1f)
            val kneelProgress = smoothStep01(kneelRaw)
            val proposeRaw = ((t - 0.50f) / 0.38f).coerceIn(0f, 1f)
            val isProposing = proposeRaw > 0f

            // Ambient dark gradient & subtle teal/green aura behind couple
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF111921), Color(0xFF0D141B))
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonGreen.copy(alpha = 0.10f + 0.08f * kneelProgress),
                        CyanBadge.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.55f, h * 0.54f),
                    radius = w * 0.38f
                ),
                center = Offset(w * 0.55f, h * 0.54f),
                radius = w * 0.38f
            )

            // Soft twinkling sky dots
            val starCoords = listOf(
                Triple(0.10f, 0.22f, 0.0f),
                Triple(0.24f, 0.16f, 1.3f),
                Triple(0.38f, 0.24f, 2.5f),
                Triple(0.54f, 0.15f, 3.8f),
                Triple(0.78f, 0.20f, 4.9f),
                Triple(0.90f, 0.28f, 5.7f)
            )
            starCoords.forEach { (sx, sy, phase) ->
                val twinkle = 0.25f + 0.45f * ((sin(t * 2f * PI.toFloat() + phase) + 1f) * 0.5f)
                drawCircle(
                    color = CyanBadge.copy(alpha = twinkle * 0.55f),
                    radius = h * 0.014f,
                    center = Offset(w * sx, h * sy)
                )
            }

            // Glowing horizon ground line
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        NeonGreen.copy(alpha = 0.45f),
                        CyanBadge.copy(alpha = 0.55f),
                        NeonGreen.copy(alpha = 0.45f),
                        Color.Transparent
                    )
                ),
                start = Offset(w * 0.08f, groundY),
                end = Offset(w * 0.92f, groundY),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Girl standing gracefully on the right (facing left)
            val girlX = w * 0.67f
            val girlBounce = if (isProposing) {
                sin(proposeRaw * 3f * PI.toFloat()).coerceAtLeast(0f) * h * 0.022f
            } else {
                sin(t * 4f * PI.toFloat()) * h * 0.008f
            }
            val girlHipY = groundY - h * 0.22f - girlBounce
            val girlShoulderY = girlHipY - h * 0.18f
            val girlHeadY = girlShoulderY - h * 0.105f
            val skinColor = Color(0xFFF6D5B8).copy(alpha = sceneAlpha)
            val hairDark = Color(0xFF1E293B).copy(alpha = sceneAlpha)
            val dressTeal = Color(0xFF14B8A6).copy(alpha = sceneAlpha)
            val dressMint = Color(0xFF2DD4BF).copy(alpha = sceneAlpha)

            // Girl ground shadow
            drawOval(
                color = NeonGreen.copy(alpha = 0.14f * sceneAlpha),
                topLeft = Offset(girlX - h * 0.11f, groundY - h * 0.02f),
                size = Size(h * 0.22f, h * 0.04f)
            )

            // Girl legs & shoes
            val legStroke = 2.6.dp.toPx()
            drawLine(
                color = skinColor,
                start = Offset(girlX - h * 0.03f, girlHipY + h * 0.04f),
                end = Offset(girlX - h * 0.035f, groundY - h * 0.015f),
                strokeWidth = legStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = skinColor,
                start = Offset(girlX + h * 0.03f, girlHipY + h * 0.04f),
                end = Offset(girlX + h * 0.035f, groundY - h * 0.015f),
                strokeWidth = legStroke,
                cap = StrokeCap.Round
            )
            drawCircle(color = dressTeal, radius = h * 0.022f, center = Offset(girlX - h * 0.04f, groundY - h * 0.012f))
            drawCircle(color = dressTeal, radius = h * 0.022f, center = Offset(girlX + h * 0.03f, groundY - h * 0.012f))

            // Girl A-line dress
            val dressPath = Path().apply {
                moveTo(girlX - h * 0.045f, girlShoulderY + h * 0.01f)
                lineTo(girlX + h * 0.045f, girlShoulderY + h * 0.01f)
                lineTo(girlX + h * 0.115f, girlHipY + h * 0.08f)
                lineTo(girlX - h * 0.115f, girlHipY + h * 0.08f)
                close()
            }
            drawPath(
                path = dressPath,
                brush = Brush.verticalGradient(listOf(dressMint, dressTeal))
            )

            // Girl hair back + head + hair clip
            drawCircle(
                color = hairDark,
                radius = h * 0.095f,
                center = Offset(girlX + h * 0.02f, girlHeadY + h * 0.01f)
            )
            drawOval(
                color = hairDark,
                topLeft = Offset(girlX - h * 0.02f, girlHeadY - h * 0.02f),
                size = Size(h * 0.135f, h * 0.20f)
            )
            drawCircle(
                color = skinColor,
                radius = h * 0.078f,
                center = Offset(girlX, girlHeadY)
            )
            // Hair bangs + teal ribbon clip
            drawArc(
                color = hairDark,
                startAngle = 190f,
                sweepAngle = 175f,
                useCenter = true,
                topLeft = Offset(girlX - h * 0.082f, girlHeadY - h * 0.085f),
                size = Size(h * 0.165f, h * 0.14f)
            )
            drawCircle(
                color = NeonGreen.copy(alpha = sceneAlpha),
                radius = h * 0.020f,
                center = Offset(girlX + h * 0.045f, girlHeadY - h * 0.055f)
            )
            // Cute eye facing left + happy blush when proposed
            drawCircle(
                color = Color(0xFF0F172A).copy(alpha = sceneAlpha),
                radius = h * 0.013f,
                center = Offset(girlX - h * 0.036f, girlHeadY - h * 0.005f)
            )
            if (kneelProgress > 0.3f) {
                drawCircle(
                    color = Color(0xFFFF6B8B).copy(alpha = 0.55f * kneelProgress * sceneAlpha),
                    radius = h * 0.020f,
                    center = Offset(girlX - h * 0.022f, girlHeadY + h * 0.026f)
                )
            }

            // Girl arm (raises gently toward heart/mouth during proposal)
            val girlHandX = lerpFloat(girlX - h * 0.055f, girlX - h * 0.068f, kneelProgress)
            val girlHandY = lerpFloat(girlHipY + h * 0.01f, girlShoulderY + h * 0.005f, kneelProgress)
            drawLine(
                color = skinColor,
                start = Offset(girlX - h * 0.025f, girlShoulderY + h * 0.025f),
                end = Offset(girlHandX, girlHandY),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Boy walking from left -> kneeling to propose
            val boyX = lerpFloat(w * 0.18f, w * 0.44f, walkProgress)
            val walkActive = if (walkRaw in 0.01f..0.98f) (1f - kneelProgress) else 0f
            val strideAngle = sin(walkRaw * 4f * 2f * PI.toFloat())
            val walkBob = cos(walkRaw * 8f * PI.toFloat()).coerceAtLeast(0f) * h * 0.018f * walkActive

            val boyStandHipY = groundY - h * 0.23f - walkBob
            val boyKneelHipY = groundY - h * 0.115f
            val boyHipY = lerpFloat(boyStandHipY, boyKneelHipY, kneelProgress)
            val boyShoulderX = boyX + kneelProgress * (h * 0.03f)
            val boyShoulderY = boyHipY - h * 0.185f
            val boyHeadX = boyShoulderX + kneelProgress * (h * 0.015f)
            val boyHeadY = boyShoulderY - h * 0.105f

            val jacketGreen = Color(0xFF00C853).copy(alpha = sceneAlpha)
            val jacketBright = Color(0xFF00E676).copy(alpha = sceneAlpha)
            val pantsColor = Color(0xFF334155).copy(alpha = sceneAlpha)
            val shoeColor = Color(0xFFE2E8F0).copy(alpha = sceneAlpha)

            // Boy ground shadow
            drawOval(
                color = NeonGreen.copy(alpha = 0.14f * sceneAlpha),
                topLeft = Offset(boyX - h * 0.12f, groundY - h * 0.02f),
                size = Size(h * 0.24f, h * 0.04f)
            )

            // Boy legs (walk stride -> kneel on one knee)
            val walkStrideX = strideAngle * h * 0.075f * walkActive
            // Back leg (kneels down to ground)
            val backKneeX = lerpFloat(boyX - walkStrideX * 0.5f, boyX - h * 0.02f, kneelProgress)
            val backKneeY = lerpFloat((boyHipY + groundY) * 0.5f, groundY - h * 0.018f, kneelProgress)
            val backFootX = lerpFloat(boyX - walkStrideX, boyX - h * 0.135f, kneelProgress)
            val backFootY = groundY - h * 0.014f
            drawLine(pantsColor, Offset(boyX, boyHipY), Offset(backKneeX, backKneeY), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(pantsColor, Offset(backKneeX, backKneeY), Offset(backFootX, backFootY), strokeWidth = 3.0.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(shoeColor, radius = h * 0.022f, center = Offset(backFootX, backFootY))

            // Front leg (steps forward at 90 deg)
            val frontKneeX = lerpFloat(boyX + walkStrideX * 0.5f, boyX + h * 0.105f, kneelProgress)
            val frontKneeY = lerpFloat((boyHipY + groundY) * 0.5f, boyHipY - h * 0.01f, kneelProgress)
            val frontFootX = lerpFloat(boyX + walkStrideX, boyX + h * 0.115f, kneelProgress)
            val frontFootY = groundY - h * 0.014f
            drawLine(pantsColor, Offset(boyX, boyHipY), Offset(frontKneeX, frontKneeY), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(pantsColor, Offset(frontKneeX, frontKneeY), Offset(frontFootX, frontFootY), strokeWidth = 3.0.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(shoeColor, radius = h * 0.022f, center = Offset(frontFootX, frontFootY))

            // Boy torso (emerald hoodie jacket)
            drawLine(
                brush = Brush.verticalGradient(listOf(jacketBright, jacketGreen)),
                start = Offset(boyShoulderX, boyShoulderY + h * 0.01f),
                end = Offset(boyX, boyHipY + h * 0.01f),
                strokeWidth = 9.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Boy head + hair tuft + eye facing right
            drawCircle(
                color = skinColor,
                radius = h * 0.078f,
                center = Offset(boyHeadX, boyHeadY)
            )
            drawArc(
                color = hairDark,
                startAngle = 175f,
                sweepAngle = 185f,
                useCenter = true,
                topLeft = Offset(boyHeadX - h * 0.084f, boyHeadY - h * 0.088f),
                size = Size(h * 0.168f, h * 0.13f)
            )
            // Cute front hair swoop
            drawCircle(
                color = hairDark,
                radius = h * 0.032f,
                center = Offset(boyHeadX + h * 0.042f, boyHeadY - h * 0.062f)
            )
            drawCircle(
                color = Color(0xFF0F172A).copy(alpha = sceneAlpha),
                radius = h * 0.013f,
                center = Offset(boyHeadX + h * 0.036f, boyHeadY - h * 0.004f)
            )

            // Boy arm holding out glowing ring box
            val armSwingX = -strideAngle * h * 0.06f * walkActive
            val boyHandX = lerpFloat(boyShoulderX + armSwingX + h * 0.035f, boyShoulderX + h * 0.21f, kneelProgress)
            val boyHandY = lerpFloat(boyHipY + h * 0.015f, boyShoulderY + h * 0.025f, kneelProgress)
            drawLine(
                color = jacketBright,
                start = Offset(boyShoulderX + h * 0.02f, boyShoulderY + h * 0.025f),
                end = Offset(boyHandX, boyHandY),
                strokeWidth = 3.0.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = skinColor,
                radius = h * 0.020f,
                center = Offset(boyHandX, boyHandY)
            )

            // Glowing Ring Box + Diamond Sparkle when kneeling / proposing
            val boxAlpha = ((kneelProgress - 0.20f) / 0.80f).coerceIn(0f, 1f) * sceneAlpha
            if (boxAlpha > 0.01f) {
                val boxCenter = Offset(boyHandX + h * 0.03f, boyHandY - h * 0.025f)
                val pulse = 0.75f + 0.25f * sin(t * 10f * PI.toFloat())
                // Glowing emerald/cyan halo around ring box
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonGreen.copy(alpha = 0.45f * boxAlpha * pulse),
                            CyanBadge.copy(alpha = 0.22f * boxAlpha),
                            Color.Transparent
                        ),
                        center = boxCenter,
                        radius = h * 0.14f
                    ),
                    center = boxCenter,
                    radius = h * 0.14f
                )
                // Ring box base
                val bw = h * 0.072f
                val bh = h * 0.048f
                drawRoundRect(
                    color = Color(0xFF0F172A).copy(alpha = boxAlpha),
                    topLeft = Offset(boxCenter.x - bw * 0.5f, boxCenter.y - bh * 0.35f),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawRoundRect(
                    color = NeonGreen.copy(alpha = 0.7f * boxAlpha),
                    topLeft = Offset(boxCenter.x - bw * 0.5f, boxCenter.y - bh * 0.35f),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                // Open ring box lid tilted back
                drawLine(
                    color = Color(0xFF1E293B).copy(alpha = boxAlpha),
                    start = Offset(boxCenter.x - bw * 0.45f, boxCenter.y - bh * 0.35f),
                    end = Offset(boxCenter.x - bw * 0.65f, boxCenter.y - bh * 0.95f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Glowing ring & diamond sparkle
                val sparkleCenter = Offset(boxCenter.x, boxCenter.y - bh * 0.55f)
                drawCircle(
                    color = Color(0xFFA7F3D0).copy(alpha = boxAlpha),
                    radius = h * 0.022f * (0.85f + 0.25f * pulse),
                    center = sparkleCenter
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.9f * boxAlpha * pulse),
                    start = Offset(sparkleCenter.x - h * 0.042f, sparkleCenter.y),
                    end = Offset(sparkleCenter.x + h * 0.042f, sparkleCenter.y),
                    strokeWidth = 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.9f * boxAlpha * pulse),
                    start = Offset(sparkleCenter.x, sparkleCenter.y - h * 0.042f),
                    end = Offset(sparkleCenter.x, sparkleCenter.y + h * 0.042f),
                    strokeWidth = 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Floating Hearts rising smoothly during proposal
            if (isProposing) {
                val heartSpecs = listOf(
                    HeartParticleSpec(xOffset = -0.06f, delay = 0.00f, sizeFactor = 0.055f, color = Color(0xFFFF5C8A)),
                    HeartParticleSpec(xOffset = 0.04f, delay = 0.14f, sizeFactor = 0.046f, color = Color(0xFFFF85A1)),
                    HeartParticleSpec(xOffset = 0.00f, delay = 0.28f, sizeFactor = 0.062f, color = NeonGreen),
                    HeartParticleSpec(xOffset = -0.03f, delay = 0.44f, sizeFactor = 0.044f, color = Color(0xFFFF5C8A)),
                    HeartParticleSpec(xOffset = 0.07f, delay = 0.58f, sizeFactor = 0.050f, color = CyanBadge)
                )
                val originX = (boyHandX + girlX) * 0.5f
                val originY = girlHeadY - h * 0.02f
                heartSpecs.forEachIndexed { idx, spec ->
                    val localProgress = ((proposeRaw - spec.delay) / (1f - spec.delay)).coerceIn(0f, 1f)
                    if (localProgress > 0f && localProgress < 1f) {
                        val hAlpha = sin(localProgress * PI.toFloat()).coerceIn(0f, 1f) * sceneAlpha
                        val riseY = originY - localProgress * (h * 0.40f)
                        val swayX = originX + w * spec.xOffset + sin(localProgress * 2.5f * PI.toFloat() + idx) * (h * 0.05f)
                        drawCuteHeart(
                            center = Offset(swayX, riseY),
                            radius = h * spec.sizeFactor * (0.75f + 0.35f * sin(localProgress * PI.toFloat())),
                            color = spec.color.copy(alpha = hAlpha)
                        )
                    }
                }
            }
        }
    }
}

private data class HeartParticleSpec(
    val xOffset: Float,
    val delay: Float,
    val sizeFactor: Float,
    val color: Color
)

private fun smoothStep01(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction.coerceIn(0f, 1f)

private fun DrawScope.drawCuteHeart(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        val topY = center.y - radius * 0.2f
        val bottomY = center.y + radius * 0.9f
        moveTo(center.x, bottomY)
        cubicTo(
            center.x - radius * 1.2f, center.y + radius * 0.25f,
            center.x - radius * 1.05f, center.y - radius * 0.85f,
            center.x, topY
        )
        cubicTo(
            center.x + radius * 1.05f, center.y - radius * 0.85f,
            center.x + radius * 1.2f, center.y + radius * 0.25f,
            center.x, bottomY
        )
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
fun BottomThreeColumnStatsRow(
    speedUpBps: Long,
    totalUpBytes: Long,
    speedDownBps: Long,
    totalDownBytes: Long,
    latencyMs: Int,
    protocolBadge: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatColumnItem(
                accentTint = CyanBadge,
                label = "↑ UPLOAD",
                primaryValue = "${formatByteCount(speedUpBps)}/s",
                secondaryValue = "Total ${formatByteCount(totalUpBytes)}",
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(38.dp)
                    .background(BorderSubtle)
            )
            StatColumnItem(
                accentTint = NeonGreen,
                label = "↓ DOWNLOAD",
                primaryValue = "${formatByteCount(speedDownBps)}/s",
                secondaryValue = "Total ${formatByteCount(totalDownBytes)}",
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(38.dp)
                    .background(BorderSubtle)
            )
            StatColumnItem(
                accentTint = if (latencyMs in 1..119) NeonGreen else ConnectingYellow,
                label = "LATENCY",
                primaryValue = if (latencyMs > 0) "$latencyMs ms" else "-- ms",
                secondaryValue = protocolBadge,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatColumnItem(
    accentTint: Color,
    label: String,
    primaryValue: String,
    secondaryValue: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = TextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.7.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = primaryValue,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = secondaryValue,
            color = accentTint,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
private fun FilterChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) NeonGreen else CardSurface,
        border = BorderStroke(1.dp, if (selected) NeonGreen else BorderSubtle)
    ) {
        Text(
            text = label,
            color = if (selected) BgDeep else TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun OnlineUpdateDialog(
    title: String = "Online Server Update",
    isUpdating: Boolean,
    statusMessage: String?,
    nodeCount: Int,
    onFetchNow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Syncs all servers from the official PAO V2Ray NET GitHub feed while preserving your custom imported configs.",
                    fontSize = 12.sp
                )
                if (isUpdating) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = NeonGreen,
                            strokeWidth = 2.dp
                        )
                        Text("Downloading & parsing server list...", color = NeonGreen, fontSize = 12.sp)
                    }
                } else {
                    Text(
                        text = statusMessage ?: "Total available nodes: $nodeCount",
                        color = CyanBadge,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onFetchNow,
                enabled = !isUpdating,
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep)
            ) {
                Text("Update Now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddImportServerBottomSheet(
    initialTab: Int = 0,
    editingNode: ServerNode? = null,
    activeNodeForExport: ServerNode? = null,
    onDismiss: () -> Unit,
    onSaveServers: (List<ServerNode>) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activeTab by remember(editingNode, initialTab) {
        mutableStateOf(if (editingNode != null) 1 else initialTab.coerceIn(0, 1))
    }

    var formError by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    // Tab 0: Link / File state
    var linkInput by remember(editingNode) { mutableStateOf("") }

    // Tab 1: Manual VLESS / VMess / Shadowsocks Config state
    var selectedProtocol by remember(editingNode) {
        mutableStateOf(editingNode?.protocol ?: VpnProtocol.VLESS)
    }
    var serverName by remember(editingNode) { mutableStateOf(editingNode?.name ?: "") }
    var serverHost by remember(editingNode) { mutableStateOf(editingNode?.host ?: "") }
    var serverPortText by remember(editingNode) {
        mutableStateOf(editingNode?.port?.toString() ?: "443")
    }
    var uuidInput by remember(editingNode) { mutableStateOf(editingNode?.uuid ?: "") }
    var ssCipher by remember(editingNode) {
        val rawPass = editingNode?.password.orEmpty()
        val inferred = editingNode?.cipher?.takeIf { it.isNotBlank() }
            ?: if (rawPass.contains(":")) rawPass.substringBefore(":").trim() else "aes-256-gcm"
        mutableStateOf(inferred.ifBlank { "aes-256-gcm" })
    }
    var ssPassword by remember(editingNode) {
        val rawPass = editingNode?.password.orEmpty()
        val cipherPrefix = editingNode?.cipher?.takeIf { it.isNotBlank() }
        val secret = when {
            cipherPrefix != null && rawPass.startsWith("$cipherPrefix:") ->
                rawPass.removePrefix("$cipherPrefix:")
            rawPass.contains(":") -> rawPass.substringAfter(":")
            else -> rawPass
        }
        mutableStateOf(secret)
    }
    var showSsPassword by remember { mutableStateOf(false) }

    var transport by remember(editingNode) {
        mutableStateOf(editingNode?.transport ?: "ws")
    }
    var security by remember(editingNode) {
        mutableStateOf(editingNode?.security ?: "none")
    }
    var sniHost by remember(editingNode) {
        mutableStateOf(editingNode?.sni ?: editingNode?.wsHost ?: "")
    }
    var pathInput by remember(editingNode) { mutableStateOf(editingNode?.path ?: "/") }
    var publicKey by remember(editingNode) { mutableStateOf(editingNode?.publicKey ?: "") }
    var shortId by remember(editingNode) { mutableStateOf(editingNode?.shortId ?: "") }
    var alterIdText by remember(editingNode) {
        mutableStateOf((editingNode?.alterId ?: 0).toString())
    }
    var vmessSecurity by remember(editingNode) {
        mutableStateOf(editingNode?.vmessSecurity ?: "auto")
    }

    // SSH WS + HTTP Proxy + Custom Payload state
    var sshUsername by remember(editingNode) {
        mutableStateOf(editingNode?.username ?: "")
    }
    var sshPassword by remember(editingNode) {
        val initialPass = if (editingNode?.protocol == VpnProtocol.SSH || editingNode?.protocol == VpnProtocol.SLOWDNS) {
            editingNode.password.orEmpty()
        } else {
            ""
        }
        mutableStateOf(initialPass)
    }
    var showSshPassword by remember { mutableStateOf(false) }
    var sshProxyHost by remember(editingNode) {
        mutableStateOf(editingNode?.proxyHost ?: "")
    }
    var sshProxyPortText by remember(editingNode) {
        mutableStateOf(editingNode?.proxyPort?.toString() ?: "")
    }
    var sshUseTls by remember(editingNode) {
        mutableStateOf(editingNode?.protocol == VpnProtocol.SSH && editingNode.security == "tls")
    }
    var sshPayloadField by remember(editingNode) {
        val initialPayload = if (editingNode != null) {
            editingNode.payload.orEmpty()
        } else {
            "GET / HTTP/1.1[crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]"
        }
        mutableStateOf(TextFieldValue(initialPayload, TextRange(initialPayload.length)))
    }

    // SlowDNS (DNSTT) state
    var slowDnsResolver by remember(editingNode) {
        mutableStateOf(editingNode?.dnsResolver ?: "1.1.1.1:53")
    }
    var slowDnsMode by remember(editingNode) {
        mutableStateOf(editingNode?.dnsMode ?: "udp")
    }
    var slowDnsNameserver by remember(editingNode) {
        mutableStateOf(
            editingNode?.nameserver
                ?: editingNode?.takeIf { it.protocol == VpnProtocol.SLOWDNS }?.host
                ?: ""
        )
    }
    var detectedSimDnsList by remember {
        mutableStateOf<List<String>>(emptyList())
    }

    val openConfigFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }.orEmpty()
                val imported = ServerRepository.importConfigText(
                    content,
                    currentDeviceId = DeviceIdManager.getDeviceId(context)
                )
                imported.onSuccess { list ->
                    onSaveServers(list)
                }.onFailure { err ->
                    formError = err.localizedMessage ?: "Failed to parse selected config file"
                }
            } catch (e: Exception) {
                formError = "File read error: ${e.localizedMessage ?: "Permission denied"}"
            }
        }
    }

    val exportPaoFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            val targetNode = editingNode ?: activeNodeForExport
            if (targetNode == null) {
                formError = "No active server selected to export"
                return@rememberLauncherForActivityResult
            }
            try {
                val locked = ServerRepository.exportLockedConfig(targetNode)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(locked.toByteArray(Charsets.UTF_8))
                }
                statusNotice = "Exported locked config (.pao) for ${targetNode.name}"
                formError = null
            } catch (e: Exception) {
                formError = "Export failed: ${e.localizedMessage ?: "Cannot write file"}"
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonGreen,
        unfocusedBorderColor = BorderSubtle,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedContainerColor = CardSurface,
        unfocusedContainerColor = CardSurface
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BgDeep,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingNode != null) "Edit Server Configuration" else "Add / Import Server",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "VLESS • VMess • Shadowsocks • SSH WS • SlowDNS • .pao/.vip",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2-Tab Switcher
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "Link / File",
                        "Manual Config"
                    ).forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) NeonGreen else Color.Transparent)
                                .clickable {
                                    activeTab = idx
                                    formError = null
                                    statusNotice = null
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) BgDeep else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    // ============================================================
                    // TAB 1: LINK / FILE
                    // ============================================================
                    0 -> {
                        Text(
                            text = "Paste vless://, vmess://, ss://, ssh://, slowdns://, or encrypted paolock:// links (multiple lines supported).",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = linkInput,
                            onValueChange = {
                                linkInput = it
                                formError = null
                            },
                            placeholder = {
                                Text(
                                    "vless://uuid@host:80?type=ws&security=none&host=cdn.host#VLESS-80\nssh://user:pass@host:80?proxy=cdn.host:80#SSH-WS\nslowdns://ns.example.com?dns=1.1.1.1:53&mode=udp&pubkey=KEY#SlowDNS",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            },
                            colors = fieldColors,
                            minLines = 4,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                                    if (clip.isBlank()) {
                                        formError = "Clipboard is empty"
                                    } else {
                                        linkInput = clip
                                        formError = null
                                    }
                                },
                                border = BorderStroke(1.dp, BorderSubtle),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    tint = CyanBadge,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste", color = TextPrimary, fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    val imported = ServerRepository.importConfigText(
                                        linkInput,
                                        currentDeviceId = DeviceIdManager.getDeviceId(context)
                                    )
                                    imported.onSuccess { list ->
                                        onSaveServers(list)
                                    }.onFailure { err ->
                                        formError = err.localizedMessage ?: "Invalid config link"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Text("Import & Save", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                formError = null
                                openConfigFileLauncher.launch(arrayOf("*/*"))
                            },
                            border = BorderStroke(1.dp, CyanBadge.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = CyanBadge,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Import Config File (.pao / .vip / .txt)",
                                color = CyanBadge,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val exportNode = editingNode ?: activeNodeForExport
                        if (exportNode != null) {
                            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)

                            Text(
                                text = "Lock / Export Active Node (${exportNode.name})",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val locked = ServerRepository.exportLockedConfig(exportNode)
                                        clipboard.setText(AnnotatedString(locked))
                                        statusNotice = "Copied encrypted paolock:// link to clipboard"
                                        formError = null
                                    },
                                    border = BorderStroke(1.dp, LockBlue.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = LockBlue,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy paolock://", color = TextPrimary, fontSize = 11.sp)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val cleanFileName = exportNode.name
                                            .lowercase(Locale.US)
                                            .replace(Regex("[^a-z0-9]+"), "_")
                                            .trim('_')
                                            .ifBlank { "pao_config" }
                                        exportPaoFileLauncher.launch("$cleanFileName.pao")
                                    },
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Save,
                                        contentDescription = null,
                                        tint = NeonGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export .pao", color = TextPrimary, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // ============================================================
                    // TAB 2: MANUAL XRAY CONFIG (VLESS, VMess, Shadowsocks)
                    // ============================================================
                    1 -> {
                        Text(
                            text = "Protocol",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VpnProtocol.entries.forEach { proto ->
                                FilterChipButton(
                                    label = proto.filterLabel,
                                    selected = selectedProtocol == proto,
                                    onClick = {
                                        selectedProtocol = proto
                                        formError = null
                                        if (proto == VpnProtocol.VMESS && security == "reality") {
                                            security = "none"
                                        }
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = serverName,
                            onValueChange = { serverName = it },
                            label = { Text("Server Name (Optional)", color = TextSecondary, fontSize = 11.sp) },
                            placeholder = { Text("SG ${selectedProtocol.displayName}", color = TextMuted, fontSize = 11.sp) },
                            colors = fieldColors,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (selectedProtocol != VpnProtocol.SLOWDNS) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = serverHost,
                                    onValueChange = { serverHost = it },
                                    label = {
                                        Text(
                                            text = if (selectedProtocol == VpnProtocol.SSH) "SSH Host / IP" else "Host / IP",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    },
                                    placeholder = { Text("cdn.example.com", color = TextMuted, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1.7f)
                                )
                                OutlinedTextField(
                                    value = serverPortText,
                                    onValueChange = { serverPortText = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = {
                                        Text(
                                            text = if (selectedProtocol == VpnProtocol.SSH) "SSH Port" else "Port (1-65535)",
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (selectedProtocol == VpnProtocol.SSH) "Quick SSH Port" else "Quick Port",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val quickPorts = if (selectedProtocol == VpnProtocol.SSH) {
                                        listOf("22", "80", "443", "8080", "8880", "2052", "2086")
                                    } else {
                                        listOf("80", "443", "2052", "2086", "8080", "8443", "8880")
                                    }
                                    quickPorts.forEach { qp ->
                                        FilterChipButton(
                                            label = qp,
                                            selected = serverPortText == qp,
                                            onClick = { serverPortText = qp }
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedProtocol == VpnProtocol.SLOWDNS) {
                            Text(
                                text = "DNS Mode",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "udp" to "UDP",
                                    "doh" to "DoH",
                                    "dot" to "DoT"
                                ).forEach { (modeKey, modeLabel) ->
                                    FilterChipButton(
                                        label = modeLabel,
                                        selected = slowDnsMode == modeKey,
                                        onClick = { slowDnsMode = modeKey }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = slowDnsResolver,
                                onValueChange = { slowDnsResolver = it },
                                label = {
                                    Text(
                                        text = when (slowDnsMode) {
                                            "doh" -> "Custom DoH Resolver URL"
                                            "dot" -> "Custom DoT Host / IP:Port"
                                            else -> "Custom DNS IP / Resolver (:Port)"
                                        },
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = when (slowDnsMode) {
                                            "doh" -> "https://1.1.1.1/dns-query"
                                            "dot" -> "1.1.1.1:853"
                                            else -> "1.1.1.1:53 or Carrier SIM DNS IP"
                                        },
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val detected = SlowDnsTunnelManager.detectActiveNetworkDns(context)
                                        detectedSimDnsList = detected
                                        if (detected.isNotEmpty()) {
                                            val firstDns = detected.first()
                                            slowDnsMode = "udp"
                                            slowDnsResolver = if (firstDns.contains(":")) firstDns else "$firstDns:53"
                                            statusNotice = "Detected SIM/Network DNS: ${detected.joinToString(", ")}"
                                            formError = null
                                        } else {
                                            formError = "No active network DNS detected — enter any custom DNS IP manually"
                                        }
                                    },
                                    border = BorderStroke(1.dp, CyanBadge.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = CyanBadge,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Auto-Detect Sim DNS",
                                        color = CyanBadge,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (detectedSimDnsList.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    detectedSimDnsList.forEach { dnsIp ->
                                        val withPort = if (dnsIp.contains(":")) dnsIp else "$dnsIp:53"
                                        FilterChipButton(
                                            label = withPort,
                                            selected = slowDnsResolver == withPort || slowDnsResolver == dnsIp,
                                            onClick = {
                                                slowDnsMode = "udp"
                                                slowDnsResolver = withPort
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = slowDnsNameserver,
                                onValueChange = { slowDnsNameserver = it },
                                label = { Text("Nameserver (NS Domain)", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("ns.example.com", color = TextMuted, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = publicKey,
                                onValueChange = { publicKey = it },
                                label = { Text("Public Key (DNSTT Pubkey)", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("Hex public key from dnstt-server", color = TextMuted, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = sshUsername,
                                    onValueChange = { sshUsername = it },
                                    label = { Text("SSH User (Opt)", color = TextSecondary, fontSize = 11.sp) },
                                    placeholder = { Text("Optional", color = TextMuted, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = sshPassword,
                                    onValueChange = { sshPassword = it },
                                    label = { Text("SSH Pass (Opt)", color = TextSecondary, fontSize = 11.sp) },
                                    placeholder = { Text("Optional", color = TextMuted, fontSize = 11.sp) },
                                    visualTransformation = if (showSshPassword) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showSshPassword = !showSshPassword }) {
                                            Icon(
                                                imageVector = if (showSshPassword) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = "Toggle SSH Password Visibility",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }
                        } else if (selectedProtocol == VpnProtocol.SSH) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = sshUsername,
                                    onValueChange = { sshUsername = it },
                                    label = { Text("Username", color = TextSecondary, fontSize = 11.sp) },
                                    placeholder = { Text("root", color = TextMuted, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = sshPassword,
                                    onValueChange = { sshPassword = it },
                                    label = { Text("Password", color = TextSecondary, fontSize = 11.sp) },
                                    visualTransformation = if (showSshPassword) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showSshPassword = !showSshPassword }) {
                                            Icon(
                                                imageVector = if (showSshPassword) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = "Toggle SSH Password Visibility",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1.2f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = sshProxyHost,
                                    onValueChange = { sshProxyHost = it },
                                    label = { Text("HTTP Proxy Host (Opt)", color = TextSecondary, fontSize = 11.sp) },
                                    placeholder = { Text("Defaults to SSH Host", color = TextMuted, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1.6f)
                                )
                                OutlinedTextField(
                                    value = sshProxyPortText,
                                    onValueChange = { sshProxyPortText = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = { Text("Proxy Port", color = TextSecondary, fontSize = 11.sp) },
                                    placeholder = { Text("80", color = TextMuted, fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Quick Proxy Port",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("22", "80", "443", "8080", "8880", "2052", "2086").forEach { qp ->
                                        FilterChipButton(
                                            label = qp,
                                            selected = sshProxyPortText == qp,
                                            onClick = { sshProxyPortText = qp }
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = sniHost,
                                    onValueChange = { sniHost = it },
                                    label = { Text("SNI / Bug Host", color = TextSecondary, fontSize = 11.sp) },
                                    placeholder = { Text("bug.example.com", color = TextMuted, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Tunnel Mode",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChipButton(
                                            label = "HTTP/WS",
                                            selected = !sshUseTls,
                                            onClick = { sshUseTls = false }
                                        )
                                        FilterChipButton(
                                            label = "TLS/SNI",
                                            selected = sshUseTls,
                                            onClick = { sshUseTls = true }
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Custom Payload (HTTP Injector / SocksHttp)",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("[crlf]", "[split]", "[host]", "[port]", "[ua]").forEach { tag ->
                                        FilterChipButton(
                                            label = tag,
                                            selected = false,
                                            onClick = {
                                                val text = sshPayloadField.text
                                                val selStart = sshPayloadField.selection.start.coerceIn(0, text.length)
                                                val selEnd = sshPayloadField.selection.end.coerceIn(0, text.length)
                                                val start = minOf(selStart, selEnd)
                                                val end = maxOf(selStart, selEnd)
                                                val updated = buildString {
                                                    append(text.substring(0, start))
                                                    append(tag)
                                                    append(text.substring(end))
                                                }
                                                sshPayloadField = TextFieldValue(
                                                    text = updated,
                                                    selection = TextRange(start + tag.length)
                                                )
                                            }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = sshPayloadField,
                                    onValueChange = { sshPayloadField = it },
                                    placeholder = {
                                        Text(
                                            "GET / HTTP/1.1[crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]",
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    },
                                    colors = fieldColors,
                                    minLines = 4,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else if (selectedProtocol == VpnProtocol.SHADOWSOCKS) {
                            Text(
                                text = "Cipher (AEAD & 2022)",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "aes-256-gcm",
                                    "chacha20-ietf-poly1305",
                                    "aes-128-gcm",
                                    "2022-blake3-aes-256-gcm",
                                    "2022-blake3-aes-128-gcm"
                                ).forEach { cipherOpt ->
                                    FilterChipButton(
                                        label = cipherOpt,
                                        selected = ssCipher == cipherOpt,
                                        onClick = { ssCipher = cipherOpt }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = ssPassword,
                                onValueChange = { ssPassword = it },
                                label = { Text("Shadowsocks Password / Key", color = TextSecondary, fontSize = 11.sp) },
                                visualTransformation = if (showSsPassword) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showSsPassword = !showSsPassword }) {
                                        Icon(
                                            imageVector = if (showSsPassword) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = "Toggle Password Visibility",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            OutlinedTextField(
                                value = uuidInput,
                                onValueChange = { uuidInput = it },
                                label = { Text("UUID", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx", color = TextMuted, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (selectedProtocol == VpnProtocol.VMESS) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = alterIdText,
                                        onValueChange = { alterIdText = it.filter { ch -> ch.isDigit() }.take(4) },
                                        label = { Text("AlterId", color = TextSecondary, fontSize = 11.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = fieldColors,
                                        singleLine = true,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    OutlinedTextField(
                                        value = vmessSecurity,
                                        onValueChange = { vmessSecurity = it },
                                        label = { Text("Cipher (auto/none)", color = TextSecondary, fontSize = 11.sp) },
                                        colors = fieldColors,
                                        singleLine = true,
                                        modifier = Modifier.weight(1.2f)
                                    )
                                }
                            }

                            Text(
                                text = "Transport",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("ws", "tcp", "grpc", "httpupgrade").forEach { net ->
                                    FilterChipButton(
                                        label = net.uppercase(),
                                        selected = transport == net,
                                        onClick = { transport = net }
                                    )
                                }
                            }

                            Text(
                                text = "Security",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val secOptions = if (selectedProtocol == VpnProtocol.VLESS) {
                                    listOf("none", "tls", "reality")
                                } else {
                                    listOf("none", "tls")
                                }
                                secOptions.forEach { sec ->
                                    FilterChipButton(
                                        label = sec.uppercase(),
                                        selected = security == sec,
                                        onClick = { security = sec }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = sniHost,
                                    onValueChange = { sniHost = it },
                                    label = { Text("SNI / WS Host", color = TextSecondary, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = pathInput,
                                    onValueChange = { pathInput = it },
                                    label = { Text("WS Path / Service", color = TextSecondary, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (selectedProtocol == VpnProtocol.VLESS && security == "reality") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = publicKey,
                                        onValueChange = { publicKey = it },
                                        label = { Text("Reality Public Key (pbk)", color = TextSecondary, fontSize = 11.sp) },
                                        colors = fieldColors,
                                        singleLine = true,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    OutlinedTextField(
                                        value = shortId,
                                        onValueChange = { shortId = it },
                                        label = { Text("ShortId (sid)", color = TextSecondary, fontSize = 11.sp) },
                                        colors = fieldColors,
                                        singleLine = true,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (selectedProtocol == VpnProtocol.SLOWDNS) {
                                    val cleanResolver = slowDnsResolver.trim()
                                    val cleanNs = slowDnsNameserver.trim()
                                    val cleanPubKey = publicKey.trim()
                                    if (cleanResolver.isBlank()) {
                                        formError = "Please enter Custom DNS IP / Resolver"
                                        return@Button
                                    }
                                    if (cleanNs.isBlank()) {
                                        formError = "Please enter Nameserver (NS Domain)"
                                        return@Button
                                    }
                                    if (cleanPubKey.isBlank()) {
                                        formError = "Please enter DNSTT Public Key"
                                        return@Button
                                    }
                                    val normalizedMode = SlowDnsTunnelManager.normalizeDnsMode(slowDnsMode, cleanResolver)
                                    val resolvedPort = ServerRepository.extractPortFromResolver(cleanResolver, normalizedMode)
                                    val resolvedName = serverName.trim().ifBlank { "SlowDNS $cleanNs" }
                                    val resolvedCode = ServerRepository.detectCountryCode(resolvedName, cleanNs, editingNode?.countryCode)
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = resolvedName,
                                        countryCode = resolvedCode,
                                        countryName = resolvedCode.ifBlank { "UN" }.uppercase(),
                                        protocol = VpnProtocol.SLOWDNS,
                                        host = cleanNs,
                                        port = resolvedPort,
                                        username = sshUsername.trim().ifBlank { null },
                                        password = sshPassword.ifBlank { null },
                                        dnsResolver = cleanResolver,
                                        dnsMode = normalizedMode,
                                        nameserver = cleanNs,
                                        publicKey = cleanPubKey,
                                        subtitle = "SlowDNS • ${normalizedMode.uppercase()} • $cleanResolver",
                                        pingMs = editingNode?.pingMs ?: 0,
                                        isProtected = editingNode?.isProtected ?: false,
                                        isCustom = true
                                    )
                                    onSaveServers(listOf(node))
                                    return@Button
                                }
                                val cleanHost = serverHost.trim()
                                val port = serverPortText.toIntOrNull()
                                if (cleanHost.isBlank()) {
                                    formError = "Please enter Host / IP"
                                    return@Button
                                }
                                if (port == null || port !in 1..65535) {
                                    formError = "Port must be between 1 and 65535"
                                    return@Button
                                }
                                if (selectedProtocol == VpnProtocol.SSH) {
                                    val cleanUser = sshUsername.trim()
                                    if (cleanUser.isBlank()) {
                                        formError = "Please enter SSH Username"
                                        return@Button
                                    }
                                    val cleanProxyHost = sshProxyHost.trim().ifBlank { null }
                                    val rawProxyPort = sshProxyPortText.trim()
                                    val parsedProxyPort = if (rawProxyPort.isNotBlank()) {
                                        rawProxyPort.toIntOrNull()?.takeIf { it in 1..65535 }
                                            ?: run {
                                                formError = "HTTP Proxy Port must be between 1 and 65535"
                                                return@Button
                                            }
                                    } else {
                                        null
                                    }
                                    val cleanSni = sniHost.trim().ifBlank { null }
                                    val cleanPayload = sshPayloadField.text.ifBlank { null }
                                    val sub = buildString {
                                        append("SSH WS • :$port")
                                        if (cleanProxyHost != null) {
                                            append(" via $cleanProxyHost:${parsedProxyPort ?: port}")
                                        }
                                    }
                                    val resolvedName = serverName.trim().ifBlank { "SSH WS $cleanHost:$port" }
                                    val resolvedCode = ServerRepository.detectCountryCode(resolvedName, cleanHost, editingNode?.countryCode)
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = resolvedName,
                                        countryCode = resolvedCode,
                                        countryName = resolvedCode.ifBlank { "UN" }.uppercase(),
                                        protocol = VpnProtocol.SSH,
                                        host = cleanHost,
                                        port = port,
                                        username = cleanUser,
                                        password = sshPassword,
                                        proxyHost = cleanProxyHost,
                                        proxyPort = parsedProxyPort,
                                        payload = cleanPayload,
                                        sni = cleanSni,
                                        transport = if (sshUseTls) "ssl" else "ws",
                                        security = if (sshUseTls) "tls" else "none",
                                        subtitle = sub,
                                        pingMs = editingNode?.pingMs ?: 0,
                                        isProtected = editingNode?.isProtected ?: false,
                                        isCustom = true
                                    )
                                    onSaveServers(listOf(node))
                                } else if (selectedProtocol == VpnProtocol.SHADOWSOCKS) {
                                    if (ssPassword.isBlank()) {
                                        formError = "Please enter Shadowsocks password"
                                        return@Button
                                    }
                                    val cipherVal = ssCipher.trim().ifBlank { "aes-256-gcm" }
                                    val resolvedName = serverName.trim().ifBlank { "SS $cleanHost:$port" }
                                    val resolvedCode = ServerRepository.detectCountryCode(resolvedName, cleanHost, editingNode?.countryCode)
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = resolvedName,
                                        countryCode = resolvedCode,
                                        countryName = resolvedCode.ifBlank { "UN" }.uppercase(),
                                        protocol = VpnProtocol.SHADOWSOCKS,
                                        host = cleanHost,
                                        port = port,
                                        password = "$cipherVal:${ssPassword.trim()}",
                                        cipher = cipherVal,
                                        subtitle = "Shadowsocks • $cipherVal • :$port",
                                        pingMs = editingNode?.pingMs ?: 0,
                                        isProtected = editingNode?.isProtected ?: false,
                                        isCustom = true
                                    )
                                    onSaveServers(listOf(node))
                                } else {
                                    val cleanUuid = uuidInput.trim()
                                    if (cleanUuid.isBlank()) {
                                        formError = "Please enter UUID"
                                        return@Button
                                    }
                                    val cleanSni = sniHost.trim().ifBlank { null }
                                    val cleanPath = pathInput.trim().ifBlank { null }
                                    val cleanPubKey = publicKey.trim().ifBlank { null }
                                    if (selectedProtocol == VpnProtocol.VLESS && security == "reality" && cleanPubKey == null) {
                                        formError = "Reality requires Public Key (pbk)"
                                        return@Button
                                    }
                                    val resolvedName = serverName.trim().ifBlank { "${selectedProtocol.displayName} $cleanHost:$port" }
                                    val resolvedCode = ServerRepository.detectCountryCode(resolvedName, cleanHost, editingNode?.countryCode)
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = resolvedName,
                                        countryCode = resolvedCode,
                                        countryName = resolvedCode.ifBlank { "UN" }.uppercase(),
                                        protocol = selectedProtocol,
                                        host = cleanHost,
                                        port = port,
                                        uuid = cleanUuid,
                                        sni = cleanSni,
                                        wsHost = cleanSni,
                                        path = cleanPath,
                                        publicKey = cleanPubKey,
                                        shortId = shortId.trim().ifBlank { null },
                                        fingerprint = editingNode?.fingerprint,
                                        flow = editingNode?.flow,
                                        alpn = editingNode?.alpn,
                                        alterId = alterIdText.toIntOrNull() ?: 0,
                                        vmessSecurity = vmessSecurity.trim().ifBlank { "auto" },
                                        encryption = editingNode?.encryption ?: "none",
                                        allowInsecure = editingNode?.allowInsecure ?: false,
                                        transport = transport,
                                        security = security,
                                        subtitle = "${selectedProtocol.displayName} • ${transport.uppercase()} / ${security.uppercase()} • :$port",
                                        pingMs = editingNode?.pingMs ?: 0,
                                        isProtected = editingNode?.isProtected ?: false,
                                        isCustom = true
                                    )
                                    onSaveServers(listOf(node))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = if (editingNode != null) "Update Server" else "Save Server",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                if (!statusNotice.isNullOrBlank()) {
                    Text(
                        text = statusNotice!!,
                        color = NeonGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!formError.isNullOrBlank()) {
                    Text(
                        text = formError!!,
                        color = DisconnectedRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun SplitTunnelingDialog(onDismiss: () -> Unit) {
    var bypassBanking by remember { mutableStateOf(true) }
    var bypassLanApps by remember { mutableStateOf(true) }
    var proxyBrowsers by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Split Tunneling", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingToggleRow("Bypass Banking Apps", bypassBanking) { bypassBanking = it }
                SettingToggleRow("Bypass Local Network", bypassLanApps) { bypassLanApps = it }
                SettingToggleRow("Proxy Browsers & Social", proxyBrowsers) { proxyBrowsers = it }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = NeonGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun SettingsDialog(
    isAdminMode: Boolean,
    announcementText: String,
    isUpdating: Boolean,
    updateStatusMessage: String?,
    bypassLan: Boolean,
    muxEnabled: Boolean,
    wakeLockEnabled: Boolean,
    onAnnouncementSave: (String) -> Unit,
    onUpdateNow: () -> Unit,
    onBypassLanChange: (Boolean) -> Unit,
    onMuxChange: (Boolean) -> Unit,
    onWakeLockChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var announcementDraft by remember(announcementText) { mutableStateOf(announcementText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Xray Core & Feed Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isAdminMode) {
                    OutlinedTextField(
                        value = announcementDraft,
                        onValueChange = { announcementDraft = it },
                        label = { Text("Announcement Banner (Admin JSON)", color = AdminGold, fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AdminGold,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Button(
                    onClick = {
                        if (isAdminMode) onAnnouncementSave(announcementDraft)
                        onUpdateNow()
                    },
                    enabled = !isUpdating,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanBadge, contentColor = BgDeep),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isUpdating) "Syncing..." else "Sync Servers Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!updateStatusMessage.isNullOrBlank()) {
                    Text(
                        text = updateStatusMessage,
                        color = CyanBadge,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                SettingToggleRow("Bypass LAN & Private IP", bypassLan, onBypassLanChange)
                SettingToggleRow("Enable Mux.Cool Concurrency", muxEnabled, onMuxChange)
                SettingToggleRow("CPU WakeLock in Tunnel", wakeLockEnabled, onWakeLockChange)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (isAdminMode) onAnnouncementSave(announcementDraft)
                onDismiss()
            }) {
                Text("Save", color = NeonGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

@Composable
fun AdminUnlockDialog(
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DrawerBg,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AdminGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Unlock Admin Mode", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter administrator password to access Export VIP Config, custom server builder, and raw engine logs.",
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMsg = null
                    },
                    label = { Text("Admin Password", color = TextSecondary, fontSize = 11.sp) },
                    visualTransformation = if (showPassword) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = "Toggle Password Visibility",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AdminGold,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = DisconnectedRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (DeviceIdManager.verifyAdminPassword(password.trim())) {
                        onUnlocked()
                    } else {
                        errorMsg = "Incorrect administrator password"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminGold, contentColor = BgDeep)
            ) {
                Text("Unlock", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun ImportVipConfigDialog(
    deviceId: String,
    onCopyDeviceId: () -> Unit,
    onDismiss: () -> Unit,
    onImported: (VipImportResult) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var rawInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    .orEmpty()
            }.onSuccess { text ->
                rawInput = text.trim()
                errorMsg = null
            }.onFailure {
                errorMsg = "Failed to read selected .pao / .vip file"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = NeonGreen,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import VIP Config", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCopyDeviceId),
                    shape = RoundedCornerShape(10.dp),
                    color = BgDeep,
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "YOUR DEVICE ID (TAP TO COPY)",
                                color = TextMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = deviceId,
                                color = NeonGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Device ID",
                            tint = NeonGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { fileLauncher.launch(arrayOf("*/*")) },
                        border = BorderStroke(1.dp, CyanBadge.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = CyanBadge,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick .pao / .vip", color = CyanBadge, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text?.trim().orEmpty()
                            if (clip.isNotBlank()) {
                                rawInput = clip
                                errorMsg = null
                            }
                        },
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paste", color = TextPrimary, fontSize = 11.sp)
                    }
                }

                OutlinedTextField(
                    value = rawInput,
                    onValueChange = {
                        rawInput = it
                        errorMsg = null
                    },
                    label = { Text("Encrypted VIP Payload (PAOVIP1:... or .pao/.vip content)", color = TextSecondary, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = DisconnectedRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = ServerRepository.importVipConfig(rawInput, deviceId)
                    result.onSuccess { res ->
                        onImported(res)
                    }.onFailure { err ->
                        errorMsg = err.localizedMessage ?: "Failed to decrypt VIP config"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep)
            ) {
                Text("Import VIP", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun ExportVipConfigDialog(
    servers: List<ServerNode>,
    targetServer: ServerNode?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val nodeToExport = targetServer ?: servers.firstOrNull()

    val dialogBg = Color(0xFF0B121E)
    val cardBg = Color(0xFF131D2E)
    val shareCyan = Color(0xFF22D3EE)

    var isLockedConfig by remember(nodeToExport?.id) { mutableStateOf(false) }
    var expiryMode by remember(nodeToExport?.id) { mutableStateOf("never") }
    var expiresAt by remember(nodeToExport?.id) { mutableStateOf("") }
    var hardwareId by remember(nodeToExport?.id) { mutableStateOf("") }
    var pendingPayload by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun computeFutureDate(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun openAndroidDatePicker() {
        val cal = Calendar.getInstance()
        if (expiresAt.isNotBlank()) {
            runCatching {
                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(expiresAt)
                if (parsed != null) cal.time = parsed
            }
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val pickedCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth)
                }
                expiresAt = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(pickedCal.time)
                expiryMode = "custom"
                errorMsg = null
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun buildExportPayload(): String? {
        val target = nodeToExport
        if (target == null) {
            errorMsg = "No server selected to export"
            return null
        }
        return runCatching {
            ServerRepository.exportConfigForDialog(
                node = target,
                locked = isLockedConfig,
                targetDeviceId = hardwareId.trim().ifBlank { null },
                expiresAt = expiresAt.trim().ifBlank { null }
            )
        }.onFailure { err ->
            errorMsg = err.localizedMessage ?: "Failed to export VIP config"
        }.getOrNull()
    }

    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val payload = pendingPayload
        if (uri != null && !payload.isNullOrBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(payload.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                errorMsg = null
                Toast.makeText(context, "Saved .pao VIP config file", Toast.LENGTH_SHORT).show()
                VpnRuntimeState.appendLog("OK", "Exported ${nodeToExport?.name ?: "server"} to .pao file")
            }.onFailure {
                errorMsg = "Could not write .pao config file"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    tint = shareCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Export VIP Config",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Selected Server Info Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (nodeToExport != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CountryFlagBadge(
                                serverName = nodeToExport.name,
                                serverHost = nodeToExport.host,
                                explicitCode = nodeToExport.countryCode,
                                sizeDp = 38
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = nodeToExport.name,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${nodeToExport.protocol.shortBadge} • ${if (isLockedConfig) "Locked Config" else "Standard Config"}",
                                    color = if (isLockedConfig) NeonGreen else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No server available. Add or sync a server first.",
                            color = DisconnectedRed,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Lock Config Toggle Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(
                        1.dp,
                        if (isLockedConfig) NeonGreen.copy(alpha = 0.55f) else BorderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { isLockedConfig = !isLockedConfig }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = isLockedConfig,
                            onCheckedChange = { isLockedConfig = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = NeonGreen,
                                uncheckedColor = TextSecondary,
                                checkmarkColor = dialogBg
                            ),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isLockedConfig) NeonGreen else shareCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Lock Config (ဖိုင်လော့ခ်ချမည်)",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isLockedConfig) {
                                    "Exports a locked VIP config that hides server details and prevents copying."
                                } else {
                                    "Exports an unlocked share link or file that can be viewed and edited."
                                },
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                // Expiration Date Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = shareCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Expiration Date",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (expiresAt.isBlank()) "No expiration" else expiresAt,
                                color = if (expiresAt.isBlank()) TextSecondary else NeonGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val chips = listOf(
                                Triple("never", "Never") {
                                    expiryMode = "never"
                                    expiresAt = ""
                                },
                                Triple("7d", "7 Days") {
                                    expiryMode = "7d"
                                    expiresAt = computeFutureDate(7)
                                },
                                Triple("15d", "15 Days") {
                                    expiryMode = "15d"
                                    expiresAt = computeFutureDate(15)
                                },
                                Triple("30d", "30 Days") {
                                    expiryMode = "30d"
                                    expiresAt = computeFutureDate(30)
                                },
                                Triple("custom", "Pick Date") {
                                    openAndroidDatePicker()
                                }
                            )
                            chips.forEach { (key, label, onSelect) ->
                                val selected = expiryMode == key
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) NeonGreen else dialogBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) NeonGreen else BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSelect() }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) dialogBg else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Hardware ID Input Box
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    OutlinedTextField(
                        value = hardwareId,
                        onValueChange = { hardwareId = it.uppercase() },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = shareCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        placeholder = {
                            Text(
                                text = "Lock to Hardware ID (Optional)",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg,
                            focusedBorderColor = shareCyan,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Leave blank to allow any phone to import and connect.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                // Action Row 1: Copy (outlined) + Share (solid #00E676)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val payload = buildExportPayload() ?: return@OutlinedButton
                            clipboard.setText(AnnotatedString(payload))
                            errorMsg = null
                            Toast.makeText(
                                context,
                                if (isLockedConfig) "Copied locked VIP config" else "Copied share config",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = cardBg,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val payload = buildExportPayload() ?: return@Button
                            errorMsg = null
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_SUBJECT,
                                    "PAO VIP Config - ${nodeToExport?.name ?: "Server"}"
                                )
                                putExtra(Intent.EXTRA_TEXT, payload)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "Share VIP Config")
                                )
                            }.onFailure {
                                clipboard.setText(AnnotatedString(payload))
                                Toast.makeText(
                                    context,
                                    "Copied to clipboard (share unavailable)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = dialogBg
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                // Action Row 2: Full-width Export File (.pao)
                OutlinedButton(
                    onClick = {
                        val payload = buildExportPayload() ?: return@OutlinedButton
                        pendingPayload = payload
                        val baseName = (nodeToExport?.name ?: "pao_vip_config")
                            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
                            .trim('_')
                            .ifBlank { "pao_vip_config" }
                        saveFileLauncher.launch("$baseName.pao")
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = cardBg,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = shareCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export File (.pao)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = DisconnectedRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun DeveloperLogsDialog(
    logs: List<LogEntry>,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DrawerBg,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = AdminGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Developer Logs (${logs.size})", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 360.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF070B10),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                if (logs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No core logs captured yet.", color = TextMuted, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(logs) { entry ->
                            val color = when (entry.level) {
                                "OK" -> NeonGreen
                                "WARN" -> DisconnectedRed
                                "CORE", "SLOWDNS" -> CyanBadge
                                else -> TextSecondary
                            }
                            Text(
                                text = "[${entry.timestamp}] [${entry.level}] ${entry.message}",
                                color = color,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onClear) {
                    Text("Clear", color = DisconnectedRed, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        val fullText = logs.joinToString("\n") {
                            "[${it.timestamp}] [${it.level}] ${it.message}"
                        }
                        clipboard.setText(AnnotatedString(fullText))
                        Toast.makeText(context, "Copied ${logs.size} log lines", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminGold, contentColor = BgDeep)
                ) {
                    Text("Copy All", fontWeight = FontWeight.ExtraBold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, color = TextPrimary, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BgDeep,
                checkedTrackColor = NeonGreen,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = BgDeep
            )
        )
    }
}

private fun formatByteCount(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val unit = 1024.0
    if (bytes < unit) return "$bytes B"
    val exp = (ln(bytes.toDouble()) / ln(unit)).toInt().coerceAtMost(3)
    val pre = "KMGT"[exp - 1]
    return String.format(Locale.US, "%.1f %sB", bytes / unit.pow(exp.toDouble()), pre)
}

@Preview(showBackground = true, backgroundColor = 0xFF0B1015)
@Composable
fun PaoV2RayPreview() {
    PaoV2RayTheme {
        PaoV2RayApp()
    }
}
