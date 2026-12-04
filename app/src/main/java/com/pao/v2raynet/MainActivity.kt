package com.pao.v2raynet

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.gson.Gson
import com.pao.v2raynet.core.CrashReporter
import com.pao.v2raynet.core.LogEntry
import com.pao.v2raynet.core.SlowDnsTunnelManager
import com.pao.v2raynet.core.TunnelState
import com.pao.v2raynet.core.VpnRuntimeState
import com.pao.v2raynet.data.ServerNode
import com.pao.v2raynet.data.ServerRepository
import com.pao.v2raynet.data.VpnProtocol
import com.pao.v2raynet.service.PaoVpnService
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

private val BgDeep = Color(0xFF0B1015)
private val CardSurface = Color(0xFF131B24)
private val CardElevated = Color(0xFF18222D)
private val BorderSubtle = Color(0xFF1F2B38)
private val NeonGreen = Color(0xFF00E676)
private val DisconnectedRed = Color(0xFFFF3B30)
private val ConnectingYellow = Color(0xFFFFD60A)
private val CyanBadge = Color(0xFF00B8D4)
private val LockBlue = Color(0xFF2979FF)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextSecondary = Color(0xFF94A3B8)
private val TextMuted = Color(0xFF64748B)

enum class BottomTab(val label: String) {
    APP("App"),
    TELEGRAM("Telegram"),
    UPDATE("Update")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashReporter.install(this)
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
    val colorScheme = darkColorScheme(
        primary = NeonGreen,
        secondary = CyanBadge,
        background = BgDeep,
        surface = CardSurface,
        onPrimary = BgDeep,
        onBackground = TextPrimary,
        onSurface = TextPrimary,
        error = DisconnectedRed
    )
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaoV2RayApp() {
    val context = LocalContext.current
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
    var announcementVersion by remember { mutableStateOf(initialBundle.version) }
    var announcementText by remember { mutableStateOf(initialBundle.announcement) }
    var serverUpdateUrl by remember { mutableStateOf(repository.getServerUpdateUrl()) }

    var isUpdatingServers by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableStateOf(BottomTab.APP) }

    val restoredCrash = remember { CrashReporter.restorePendingCrashToLog(context) }

    var isLogExpanded by remember { mutableStateOf(restoredCrash) }
    var showServerSheet by remember { mutableStateOf(false) }
    var showCustomServerDialog by remember { mutableStateOf(false) }
    var customDialogInitialTab by remember { mutableStateOf(0) } // 0 = Link/File, 1 = Manual Config
    var editingCustomServer by remember { mutableStateOf<ServerNode?>(null) }
    var showServerUpdateUrlDialog by remember { mutableStateOf(false) }
    var showSplitTunnelDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showTelegramDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    var bypassLan by remember { mutableStateOf(true) }
    var muxEnabled by remember { mutableStateOf(false) }
    var wakeLockEnabled by remember { mutableStateOf(true) }

    fun startVpnService() {
        val target = selectedServer
        if (target == null) {
            VpnRuntimeState.appendLog("WARN", "No server selected. Tap + Add or Update first.")
            showServerSheet = true
            return
        }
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
            isLogExpanded = true
        }
    }

    fun stopVpnService() {
        try {
            val intent = Intent(context, PaoVpnService::class.java).apply {
                action = PaoVpnService.ACTION_STOP
            }
            context.startService(intent)
        } catch (t: Throwable) {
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

    fun performOnlineServerUpdate(urlToFetch: String = serverUpdateUrl, silentOnFailure: Boolean = false) {
        if (isUpdatingServers) return
        scope.launch {
            isUpdatingServers = true
            updateStatusMessage = "Fetching subscription feed..."
            VpnRuntimeState.appendLog("INFO", "Fetching subscription: $urlToFetch")

            val result = repository.fetchOnlineServers(urlToFetch)
            result.onSuccess { bundle ->
                repository.setServerUpdateUrl(urlToFetch)
                serverUpdateUrl = repository.getServerUpdateUrl()
                servers = bundle.servers
                announcementVersion = bundle.version
                announcementText = bundle.announcement
                val currentId = selectedServer?.id
                val nextSelected = bundle.servers.firstOrNull { it.id == currentId }
                    ?: bundle.servers.firstOrNull()
                selectedServer = nextSelected
                repository.setSelectedServerId(nextSelected?.id)
                updateStatusMessage = "Synced ${bundle.servers.size} servers (${bundle.version})"
                VpnRuntimeState.appendLog("OK", "Subscription synced: ${bundle.servers.size} nodes (${bundle.version})")
            }.onFailure { err ->
                val reason = err.localizedMessage ?: "Network unavailable"
                updateStatusMessage = "Update failed • $reason"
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
                if (selectedServer == null) {
                    VpnRuntimeState.appendLog("WARN", "Server list is empty. Tap + Add or Update to add a server.")
                    showServerSheet = true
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

    Scaffold(
        containerColor = BgDeep,
        topBar = {
            TopHeaderBar(
                onAddCustomServer = {
                    editingCustomServer = null
                    customDialogInitialTab = 1
                    showCustomServerDialog = true
                },
                onImportConfig = {
                    editingCustomServer = null
                    customDialogInitialTab = 0
                    showCustomServerDialog = true
                },
                onServerUpdateUrl = { showServerUpdateUrlDialog = true },
                onSplitTunneling = { showSplitTunnelDialog = true },
                onSettings = { showSettingsDialog = true }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgDeep)
                    .navigationBarsPadding()
            ) {
                ExpandableConnectionLogBar(
                    tunnelState = tunnelState,
                    logs = logs,
                    expanded = isLogExpanded,
                    onToggleExpand = { isLogExpanded = !isLogExpanded },
                    onClearLogs = { VpnRuntimeState.clearLogs() }
                )
                PaoBottomNavigationBar(
                    activeTab = activeTab,
                    isUpdating = isUpdatingServers,
                    onTabSelected = { tab ->
                        activeTab = tab
                        when (tab) {
                            BottomTab.APP -> Unit
                            BottomTab.TELEGRAM -> showTelegramDialog = true
                            BottomTab.UPDATE -> {
                                showUpdateDialog = true
                                performOnlineServerUpdate()
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            AnnouncementBar(
                versionBadge = announcementVersion,
                text = announcementText,
                isUpdating = isUpdatingServers
            )

            Spacer(modifier = Modifier.height(12.dp))

            LiveTrafficAndProtocolCard(
                totalDownBytes = traffic.totalDownBytes,
                speedDownBps = traffic.speedDownBps,
                totalUpBytes = traffic.totalUpBytes,
                speedUpBps = traffic.speedUpBps,
                protocolLabel = selectedServer?.let { "${it.protocol.shortBadge} :${it.port}" } ?: "NO NODE"
            )

            Spacer(modifier = Modifier.height(12.dp))

            ServerNodeSelectorCard(
                server = selectedServer,
                onClick = { showServerSheet = true }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                PowerButtonSection(
                    tunnelState = tunnelState,
                    onClick = { toggleVpnConnection() }
                )
            }
        }
    }

    if (showServerSheet) {
        ServerSelectionBottomSheet(
            servers = servers,
            selectedServer = selectedServer,
            onDismiss = { showServerSheet = false },
            onAddServer = {
                showServerSheet = false
                editingCustomServer = null
                customDialogInitialTab = 0
                showCustomServerDialog = true
            },
            onEditCustomServer = { node ->
                showServerSheet = false
                editingCustomServer = node
                customDialogInitialTab = 1
                showCustomServerDialog = true
            },
            onDeleteCustomServer = { node ->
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
                showServerSheet = false
                VpnRuntimeState.appendLog(
                    "INFO",
                    "Selected node: ${node.name} (${node.protocol.displayName} :${node.port})"
                )
                if (tunnelState != TunnelState.DISCONNECTED) {
                    stopVpnService()
                }
            }
        )
    }

    if (showCustomServerDialog) {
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

    if (showServerUpdateUrlDialog) {
        OnlineUpdateDialog(
            title = "Server Update URL",
            currentUrl = serverUpdateUrl,
            isUpdating = isUpdatingServers,
            statusMessage = updateStatusMessage,
            nodeCount = servers.size,
            onSaveUrlOnly = { newUrl ->
                repository.setServerUpdateUrl(newUrl)
                serverUpdateUrl = repository.getServerUpdateUrl()
                VpnRuntimeState.appendLog("INFO", "Saved Server Update URL")
            },
            onFetchNow = { customUrl -> performOnlineServerUpdate(customUrl) },
            onDismiss = { showServerUpdateUrlDialog = false }
        )
    }

    if (showSplitTunnelDialog) {
        SplitTunnelingDialog(onDismiss = { showSplitTunnelDialog = false })
    }

    if (showSettingsDialog) {
        SettingsDialog(
            updateUrl = serverUpdateUrl,
            isUpdating = isUpdatingServers,
            updateStatusMessage = updateStatusMessage,
            bypassLan = bypassLan,
            muxEnabled = muxEnabled,
            wakeLockEnabled = wakeLockEnabled,
            onUpdateUrlSave = { newUrl ->
                repository.setServerUpdateUrl(newUrl)
                serverUpdateUrl = repository.getServerUpdateUrl()
                VpnRuntimeState.appendLog("INFO", "Saved Server Update URL")
            },
            onUpdateNow = { customUrl -> performOnlineServerUpdate(customUrl) },
            onBypassLanChange = { bypassLan = it },
            onMuxChange = { muxEnabled = it },
            onWakeLockChange = { wakeLockEnabled = it },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showTelegramDialog) {
        AlertDialog(
            onDismissRequest = {
                showTelegramDialog = false
                activeTab = BottomTab.APP
            },
            containerColor = CardSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("PAO V2Ray NET Telegram", fontWeight = FontWeight.Bold) },
            text = {
                Text("Join @paov2raynet on Telegram for daily VLESS, VMess, Shadowsocks, SSH WS & SlowDNS updates.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showTelegramDialog = false
                    activeTab = BottomTab.APP
                }) {
                    Text("Close", color = NeonGreen)
                }
            }
        )
    }

    if (showUpdateDialog) {
        OnlineUpdateDialog(
            title = "Online Server Update",
            currentUrl = serverUpdateUrl,
            isUpdating = isUpdatingServers,
            statusMessage = updateStatusMessage,
            nodeCount = servers.size,
            onSaveUrlOnly = { newUrl ->
                repository.setServerUpdateUrl(newUrl)
                serverUpdateUrl = repository.getServerUpdateUrl()
            },
            onFetchNow = { customUrl -> performOnlineServerUpdate(customUrl) },
            onDismiss = {
                showUpdateDialog = false
                activeTab = BottomTab.APP
            }
        )
    }
}

@Composable
fun TopHeaderBar(
    onAddCustomServer: () -> Unit,
    onImportConfig: () -> Unit,
    onServerUpdateUrl: () -> Unit,
    onSplitTunneling: () -> Unit,
    onSettings: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgDeep)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeonGreen.copy(alpha = 0.14f))
                    .border(1.dp, NeonGreen.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "PAO V2Ray NET Logo",
                    tint = NeonGreen,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "PAO V2Ray NET",
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CyanBadge.copy(alpha = 0.16f))
                            .border(1.dp, CyanBadge.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "NO ADS",
                            color = CyanBadge,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Xray, SSH WS & SlowDNS • VLESS / VMess / SS / SSH / DNSTT",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More Options",
                    tint = TextPrimary
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = CardElevated
            ) {
                DropdownMenuItem(
                    text = { Text("Add Custom Server", color = TextPrimary) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = NeonGreen)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddCustomServer()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Import URI Config", color = TextPrimary) },
                    leadingIcon = {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = CyanBadge)
                    },
                    onClick = {
                        menuExpanded = false
                        onImportConfig()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Server Update URL", color = TextPrimary) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = CyanBadge)
                    },
                    onClick = {
                        menuExpanded = false
                        onServerUpdateUrl()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Split Tunneling", color = TextPrimary) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = NeonGreen)
                    },
                    onClick = {
                        menuExpanded = false
                        onSplitTunneling()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Settings", color = TextPrimary) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = TextSecondary)
                    },
                    onClick = {
                        menuExpanded = false
                        onSettings()
                    }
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
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        text = versionBadge,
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
                    modifier = Modifier.size(18.dp)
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
fun LiveTrafficAndProtocolCard(
    totalDownBytes: Long,
    speedDownBps: Long,
    totalUpBytes: Long,
    speedUpBps: Long,
    protocolLabel: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(NeonGreen.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Download",
                        tint = NeonGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = formatByteCount(totalDownBytes),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${formatByteCount(speedDownBps)}/s",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(CyanBadge.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Upload",
                        tint = CyanBadge,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = formatByteCount(totalUpBytes),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${formatByteCount(speedUpBps)}/s",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .border(1.2.dp, CyanBadge, RoundedCornerShape(50))
                    .background(CyanBadge.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = protocolLabel,
                    color = CyanBadge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ServerNodeSelectorCard(
    server: ServerNode?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (server != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data("https://flagcdn.com/w160/${server.countryCode}.png")
                        .crossfade(true)
                        .build(),
                    contentDescription = "${server.countryName} Flag",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, BorderSubtle, CircleShape)
                        .background(CardElevated)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, BorderSubtle, CircleShape)
                        .background(CardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Server",
                        tint = CyanBadge,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SERVER NODE",
                    color = CyanBadge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = server?.name ?: "No Server Selected",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (server?.isProtected == true) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Protected Config",
                            tint = LockBlue,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = server?.subtitle ?: "Tap + Add to import or Update to sync",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(NeonGreen.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Select Server",
                    tint = NeonGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun PowerButtonSection(
    tunnelState: TunnelState,
    onClick: () -> Unit
) {
    val accentColor by animateColorAsState(
        targetValue = when (tunnelState) {
            TunnelState.DISCONNECTED -> DisconnectedRed
            TunnelState.CONNECTING -> ConnectingYellow
            TunnelState.CONNECTED -> NeonGreen
        },
        animationSpec = tween(350),
        label = "PowerAccent"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "RingPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (tunnelState == TunnelState.CONNECTING) 1.08f else 1.04f,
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

    val innerLabel = when (tunnelState) {
        TunnelState.DISCONNECTED -> "TAP START"
        TunnelState.CONNECTING -> "CONNECTING"
        TunnelState.CONNECTED -> "CONNECTED"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(196.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(196.dp)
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
                    .size(164.dp)
                    .rotate(if (tunnelState == TunnelState.CONNECTING) sweepRotation else 0f)
            ) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.25f),
                    style = Stroke(width = 6.dp.toPx())
                )
                if (tunnelState == TunnelState.CONNECTING) {
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 110f,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    drawCircle(
                        color = accentColor,
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(138.dp)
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
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = innerLabel,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = tunnelState.label,
            color = accentColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Ad-Free • Unlimited • Tap power button to connect",
            color = TextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ExpandableConnectionLogBar(
    tunnelState: TunnelState,
    logs: List<LogEntry>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onClearLogs: () -> Unit
) {
    val dotColor = when (tunnelState) {
        TunnelState.DISCONNECTED -> DisconnectedRed
        TunnelState.CONNECTING -> ConnectingYellow
        TunnelState.CONNECTED -> NeonGreen
    }
    val statusText = when (tunnelState) {
        TunnelState.DISCONNECTED -> "Disconnected"
        TunnelState.CONNECTING -> "Connecting"
        TunnelState.CONNECTED -> "Connected"
    }
    val latestLine = logs.lastOrNull()?.let { "[${it.timestamp}] ${it.message}" } ?: "No logs"
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size, expanded) {
        if (expanded && logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$statusText • Connection Log (${logs.size})",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = latestLine,
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (expanded) {
                    IconButton(
                        onClick = onClearLogs,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear Logs",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Toggle Log View",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF080C10))
                ) {
                    HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 180.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(logs) { entry ->
                            val levelColor = when (entry.level) {
                                "OK" -> NeonGreen
                                "WARN" -> DisconnectedRed
                                "CORE", "SLOWDNS" -> CyanBadge
                                else -> TextSecondary
                            }
                            Text(
                                text = "[${entry.timestamp}] [${entry.level}] ${entry.message}",
                                color = levelColor,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaoBottomNavigationBar(
    activeTab: BottomTab,
    isUpdating: Boolean,
    onTabSelected: (BottomTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CardSurface,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(
                label = "App",
                icon = Icons.Rounded.GridView,
                selected = activeTab == BottomTab.APP,
                isLoading = false,
                onClick = { onTabSelected(BottomTab.APP) },
                modifier = Modifier.weight(1f)
            )
            BottomTabItem(
                label = "Telegram",
                icon = Icons.AutoMirrored.Rounded.Send,
                selected = activeTab == BottomTab.TELEGRAM,
                isLoading = false,
                onClick = { onTabSelected(BottomTab.TELEGRAM) },
                modifier = Modifier.weight(1f)
            )
            BottomTabItem(
                label = "Update",
                icon = Icons.Rounded.Refresh,
                selected = activeTab == BottomTab.UPDATE,
                isLoading = isUpdating,
                onClick = { onTabSelected(BottomTab.UPDATE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) NeonGreen else TextSecondary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = NeonGreen,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSelectionBottomSheet(
    servers: List<ServerNode>,
    selectedServer: ServerNode?,
    onDismiss: () -> Unit,
    onAddServer: () -> Unit,
    onEditCustomServer: (ServerNode) -> Unit,
    onDeleteCustomServer: (ServerNode) -> Unit,
    onSelectServer: (ServerNode) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeFilter by remember { mutableStateOf<VpnProtocol?>(null) }

    val filteredServers = remember(servers, activeFilter) {
        if (activeFilter == null) servers else servers.filter { it.protocol == activeFilter }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BgDeep,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Select Server Node",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "VLESS • VMess • Shadowsocks • SSH WS • SlowDNS",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddServer),
                    shape = RoundedCornerShape(12.dp),
                    color = NeonGreen.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Custom Server",
                            tint = NeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add",
                            color = NeonGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipButton(
                    label = "All",
                    selected = activeFilter == null,
                    onClick = { activeFilter = null }
                )
                VpnProtocol.entries.forEach { protocol ->
                    FilterChipButton(
                        label = protocol.filterLabel,
                        selected = activeFilter == protocol,
                        onClick = { activeFilter = protocol }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (filteredServers.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = CardSurface,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (servers.isEmpty()) "No Servers Loaded" else "No Matching Servers",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (servers.isEmpty()) {
                                "Tap + Add above to paste vless://, vmess://, ss://, ssh://, slowdns:// links or tap Update in the bottom bar to sync your subscription URL."
                            } else {
                                "No servers found for ${activeFilter?.displayName}. Switch filter to All."
                            },
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(filteredServers, key = { it.id }) { node ->
                        val isSelected = selectedServer != null && node.id == selectedServer.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectServer(node) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) CardElevated else CardSurface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) NeonGreen else BorderSubtle
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data("https://flagcdn.com/w160/${node.countryCode}.png")
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = node.countryName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, BorderSubtle, CircleShape)
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = node.name,
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (node.isProtected) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = LockBlue,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        } else if (node.isCustom) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "CUSTOM",
                                                color = NeonGreen,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = node.subtitle,
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val detailLine = buildString {
                                        if (node.protocol == VpnProtocol.SLOWDNS) {
                                            append("DNS: ${node.dnsResolver ?: node.host}")
                                            append(" (${(node.dnsMode ?: "udp").uppercase()})")
                                            node.nameserver?.takeIf { it.isNotBlank() }?.let {
                                                append(" • NS: $it")
                                            }
                                        } else {
                                            append(node.host)
                                            node.proxyHost?.takeIf { it.isNotBlank() }?.let {
                                                append(" • Proxy: $it:${node.proxyPort ?: node.port}")
                                            }
                                            node.sni?.let { append(" • SNI: $it") }
                                            node.path?.let { append(" • Path: $it") }
                                        }
                                    }
                                    Text(
                                        text = detailLine,
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .border(1.dp, CyanBadge.copy(alpha = 0.7f), RoundedCornerShape(50))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${node.protocol.shortBadge} :${node.port}",
                                            color = CyanBadge,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (node.isCustom) {
                                            val clipboard = LocalClipboardManager.current
                                            IconButton(
                                                onClick = {
                                                    val lockedUri = ServerRepository.exportLockedConfig(node)
                                                    clipboard.setText(AnnotatedString(lockedUri))
                                                    VpnRuntimeState.appendLog(
                                                        "OK",
                                                        "Copied locked paolock:// config for ${node.name}"
                                                    )
                                                },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lock,
                                                    contentDescription = "Lock & Copy paolock://",
                                                    tint = LockBlue,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onEditCustomServer(node) },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Edit Custom Server",
                                                    tint = CyanBadge,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteCustomServer(node) },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete Custom Server",
                                                    tint = DisconnectedRed,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = if (node.pingMs > 0) "${node.pingMs} ms" else "SUB",
                                                color = if (node.pingMs > 0 && node.pingMs < 80) NeonGreen else CyanBadge,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                        if (isSelected) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = NeonGreen,
                                                modifier = Modifier.size(15.dp)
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
    currentUrl: String,
    isUpdating: Boolean,
    statusMessage: String?,
    nodeCount: Int,
    onSaveUrlOnly: (String) -> Unit,
    onFetchNow: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste or edit your JSON, Base64, or URI subscription URL. Custom imported servers stay preserved on update.",
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Subscription / Raw JSON URL", color = TextSecondary, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text?.trim()
                            if (!clip.isNullOrBlank()) {
                                urlInput = clip
                            }
                        },
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            tint = CyanBadge,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paste URL", color = TextPrimary, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { urlInput = ServerRepository.DEFAULT_GITHUB_RAW_URL },
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset Default", color = TextSecondary, fontSize = 11.sp)
                    }
                }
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
                        Text("Downloading & parsing subscription...", color = NeonGreen, fontSize = 12.sp)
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        onSaveUrlOnly(urlInput)
                        onDismiss()
                    },
                    enabled = !isUpdating
                ) {
                    Text("Save URL", color = CyanBadge, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        onSaveUrlOnly(urlInput)
                        onFetchNow(urlInput)
                    },
                    enabled = !isUpdating,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep)
                ) {
                    Text("Update Now", fontWeight = FontWeight.Bold)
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
                val imported = ServerRepository.importConfigText(content)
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
                                    val imported = ServerRepository.importConfigText(linkInput)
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
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = serverName.trim().ifBlank { "SlowDNS $cleanNs" },
                                        countryCode = editingNode?.countryCode ?: "sg",
                                        countryName = editingNode?.countryName ?: "SG",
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
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = serverName.trim().ifBlank { "SSH WS $cleanHost:$port" },
                                        countryCode = editingNode?.countryCode ?: "sg",
                                        countryName = editingNode?.countryName ?: "SG",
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
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = serverName.trim().ifBlank { "SS $cleanHost:$port" },
                                        countryCode = editingNode?.countryCode ?: "sg",
                                        countryName = editingNode?.countryName ?: "SG",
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
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = serverName.trim().ifBlank { "${selectedProtocol.displayName} $cleanHost:$port" },
                                        countryCode = editingNode?.countryCode ?: "sg",
                                        countryName = editingNode?.countryName ?: "SG",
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
    updateUrl: String,
    isUpdating: Boolean,
    updateStatusMessage: String?,
    bypassLan: Boolean,
    muxEnabled: Boolean,
    wakeLockEnabled: Boolean,
    onUpdateUrlSave: (String) -> Unit,
    onUpdateNow: (String) -> Unit,
    onBypassLanChange: (Boolean) -> Unit,
    onMuxChange: (Boolean) -> Unit,
    onWakeLockChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var urlDraft by remember(updateUrl) { mutableStateOf(updateUrl) }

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
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("Server Update URL (GitHub Raw)", color = TextSecondary, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text?.trim()
                            if (!clip.isNullOrBlank()) {
                                urlDraft = clip
                            }
                        },
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Paste URL", color = TextPrimary, fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            onUpdateUrlSave(urlDraft)
                            onUpdateNow(urlDraft)
                        },
                        enabled = !isUpdating,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanBadge, contentColor = BgDeep),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isUpdating) "Updating..." else "Update Now",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                onUpdateUrlSave(urlDraft)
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
