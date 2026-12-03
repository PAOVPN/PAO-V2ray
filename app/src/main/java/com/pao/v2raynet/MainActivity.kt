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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.gson.Gson
import com.pao.v2raynet.core.LogEntry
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

    var isLogExpanded by remember { mutableStateOf(false) }
    var showServerSheet by remember { mutableStateOf(false) }
    var showCustomServerDialog by remember { mutableStateOf(false) }
    var customDialogInitialTab by remember { mutableStateOf(0) } // 0 = Link/File, 1 = SSH, 2 = SlowDNS/UDP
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
    }

    fun stopVpnService() {
        val intent = Intent(context, PaoVpnService::class.java).apply {
            action = PaoVpnService.ACTION_STOP
        }
        context.startService(intent)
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
                customDialogInitialTab = when (node.protocol) {
                    VpnProtocol.SSH_WS -> 1
                    VpnProtocol.SLOWDNS, VpnProtocol.ZIVPN_UDP -> 2
                    else -> 0
                }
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
                Text("Join @paov2raynet on Telegram for daily VLESS, VMess, Shadowsocks, SSH WebSocket & SlowDNS updates.")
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
                    text = "Xray Core • VLESS / VMess / SSH / SlowDNS",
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
                                "CORE" -> CyanBadge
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
                        text = "VLESS • VMess • Shadowsocks • SSH-WS • SlowDNS",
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
                        label = protocol.shortBadge,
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
                                "Tap + Add above to paste vless://, vmess://, ss:// links or tap Update in the bottom bar to sync your subscription URL."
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
                                        append(node.host.ifBlank { node.nameserver ?: "slowdns" })
                                        node.sni?.let { append(" • SNI: $it") }
                                        node.nameserver?.let { append(" • NS: $it") }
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
        mutableStateOf(
            when (editingNode?.protocol) {
                VpnProtocol.SSH_WS -> 1
                VpnProtocol.SLOWDNS, VpnProtocol.ZIVPN_UDP -> 2
                null -> initialTab.coerceIn(0, 2)
                else -> 0
            }
        )
    }

    var formError by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    // Tab 0: Link / File state
    var linkInput by remember(editingNode) { mutableStateOf("") }
    val isEditingV2RayNode = editingNode != null && editingNode.protocol in listOf(
        VpnProtocol.VLESS,
        VpnProtocol.VMESS,
        VpnProtocol.SHADOWSOCKS,
        VpnProtocol.WEBSOCKET,
        VpnProtocol.TROJAN
    )
    var v2rayName by remember(editingNode) { mutableStateOf(editingNode?.name ?: "") }
    var v2rayHost by remember(editingNode) { mutableStateOf(editingNode?.host ?: "") }
    var v2rayPortText by remember(editingNode) { mutableStateOf((editingNode?.port ?: 443).toString()) }
    var v2rayUuidOrPass by remember(editingNode) {
        mutableStateOf(editingNode?.uuid ?: editingNode?.password ?: "")
    }
    var v2raySni by remember(editingNode) { mutableStateOf(editingNode?.sni ?: "") }
    var v2rayPath by remember(editingNode) { mutableStateOf(editingNode?.path ?: "/") }

    // Tab 1: SSH Tunnel state
    var sshName by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.SSH_WS) editingNode.name else "")
    }
    var sshHost by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.SSH_WS) editingNode.host else "")
    }
    var sshPortText by remember(editingNode) {
        mutableStateOf(
            if (editingNode?.protocol == VpnProtocol.SSH_WS) editingNode.port.toString() else "80"
        )
    }
    val initialSshCreds = remember(editingNode) {
        val raw = if (editingNode?.protocol == VpnProtocol.SSH_WS) editingNode.password.orEmpty() else ""
        if (raw.contains(":")) raw.split(":", limit = 2) else listOf(raw, "")
    }
    var sshUser by remember(editingNode) { mutableStateOf(initialSshCreds[0]) }
    var sshPass by remember(editingNode) { mutableStateOf(initialSshCreds.getOrElse(1) { "" }) }
    var showSshPassword by remember { mutableStateOf(false) }
    var sshHttpProxy by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.SSH_WS) editingNode.httpProxy.orEmpty() else "")
    }
    var sshSni by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.SSH_WS) editingNode.sni.orEmpty() else "")
    }
    var sshPayload by remember(editingNode) {
        mutableStateOf(
            if (editingNode?.protocol == VpnProtocol.SSH_WS && !editingNode.customPayload.isNullOrBlank()) {
                editingNode.customPayload
            } else {
                "GET [path] HTTP/1.1[crlf]Host: [sni][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]"
            }
        )
    }

    // Tab 2: SlowDNS / UDP state
    var tab2Mode by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.ZIVPN_UDP) 1 else 0) // 0=SlowDNS, 1=ZIVPN UDP
    }
    var slowDnsName by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.SLOWDNS) editingNode.name else "")
    }
    var slowDnsNameserver by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.SLOWDNS) editingNode.nameserver.orEmpty() else "")
    }
    var slowDnsPublicKey by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.SLOWDNS) editingNode.publicKey.orEmpty() else "")
    }
    var slowDnsResolver by remember(editingNode) {
        mutableStateOf(
            if (editingNode?.protocol == VpnProtocol.SLOWDNS) editingNode.dnsServer ?: "1.1.1.1:53" else "1.1.1.1:53"
        )
    }
    var slowDnsSshHost by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.SLOWDNS) editingNode.host else "")
    }
    var slowDnsPortText by remember(editingNode) {
        mutableStateOf(
            if (editingNode?.protocol == VpnProtocol.SLOWDNS) editingNode.port.toString() else "5300"
        )
    }
    val initialSlowDnsCreds = remember(editingNode) {
        val raw = if (editingNode?.protocol == VpnProtocol.SLOWDNS) editingNode.password.orEmpty() else ""
        if (raw.contains(":")) raw.split(":", limit = 2) else listOf(raw, "")
    }
    var slowDnsUser by remember(editingNode) { mutableStateOf(initialSlowDnsCreds[0]) }
    var slowDnsPass by remember(editingNode) { mutableStateOf(initialSlowDnsCreds.getOrElse(1) { "" }) }
    var showSlowDnsPass by remember { mutableStateOf(false) }

    var zivpnName by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.ZIVPN_UDP) editingNode.name else "")
    }
    var zivpnHost by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.ZIVPN_UDP) editingNode.host else "")
    }
    var zivpnPortText by remember(editingNode) {
        mutableStateOf(
            if (editingNode?.protocol == VpnProtocol.ZIVPN_UDP) editingNode.port.toString() else "5667"
        )
    }
    var zivpnPassword by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.ZIVPN_UDP) editingNode.password.orEmpty() else "")
    }
    var showZivpnPass by remember { mutableStateOf(false) }
    var zivpnObfs by remember(editingNode) {
        mutableStateOf(if (editingNode?.protocol == VpnProtocol.ZIVPN_UDP) editingNode.sni ?: editingNode.obfs.orEmpty() else "")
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
                        text = "V2Ray Links • .pao/.vip/.txt • SSH Tunnel • SlowDNS / ZIVPN",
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

            // 3-Tab Switcher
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
                        "SSH Tunnel",
                        "SlowDNS / UDP"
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
                                fontSize = 11.sp,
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
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    // ============================================================
                    // TAB 1: LINK / FILE
                    // ============================================================
                    0 -> {
                        if (isEditingV2RayNode && editingNode != null) {
                            Text(
                                text = "Editing ${editingNode.protocol.displayName} Node",
                                color = CyanBadge,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = v2rayName,
                                onValueChange = { v2rayName = it },
                                label = { Text("Server Name", color = TextSecondary, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = v2rayHost,
                                    onValueChange = { v2rayHost = it },
                                    label = { Text("Host / IP", color = TextSecondary, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1.7f)
                                )
                                OutlinedTextField(
                                    value = v2rayPortText,
                                    onValueChange = { v2rayPortText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Port", color = TextSecondary, fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                            OutlinedTextField(
                                value = v2rayUuidOrPass,
                                onValueChange = { v2rayUuidOrPass = it },
                                label = {
                                    Text(
                                        if (editingNode.protocol in listOf(VpnProtocol.SHADOWSOCKS, VpnProtocol.TROJAN)) {
                                            "Password / Method:Password"
                                        } else {
                                            "UUID"
                                        },
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = v2raySni,
                                    onValueChange = { v2raySni = it },
                                    label = { Text("SNI / Host", color = TextSecondary, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = v2rayPath,
                                    onValueChange = { v2rayPath = it },
                                    label = { Text("WS Path / Service", color = TextSecondary, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = {
                                    val cleanHost = v2rayHost.trim()
                                    val port = v2rayPortText.toIntOrNull()
                                    if (cleanHost.isBlank()) {
                                        formError = "Host / IP is required"
                                        return@Button
                                    }
                                    if (port == null || port !in 1..65535) {
                                        formError = "Port must be between 1 and 65535"
                                        return@Button
                                    }
                                    val updated = editingNode.copy(
                                        name = v2rayName.trim().ifBlank { editingNode.name },
                                        host = cleanHost,
                                        port = port,
                                        uuid = if (editingNode.protocol in listOf(VpnProtocol.SHADOWSOCKS, VpnProtocol.TROJAN)) {
                                            editingNode.uuid
                                        } else {
                                            v2rayUuidOrPass.trim()
                                        },
                                        password = if (editingNode.protocol in listOf(VpnProtocol.SHADOWSOCKS, VpnProtocol.TROJAN)) {
                                            v2rayUuidOrPass.trim()
                                        } else {
                                            editingNode.password
                                        },
                                        sni = v2raySni.trim().ifBlank { null },
                                        path = v2rayPath.trim().ifBlank { null },
                                        subtitle = "Custom ${editingNode.protocol.displayName} • :$port",
                                        isCustom = true
                                    )
                                    onSaveServers(listOf(updated))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Update Node", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                text = "Paste vless://, vmess://, ss://, trojan://, ssh://, zivpn://, or encrypted paolock:// links (multiple lines supported).",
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
                                        "vless://uuid@host:443?type=ws&security=tls&sni=cdn.host#Node\npaolock://...",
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
                    }

                    // ============================================================
                    // TAB 2: SSH TUNNEL
                    // ============================================================
                    1 -> {
                        OutlinedTextField(
                            value = sshName,
                            onValueChange = { sshName = it },
                            label = { Text("Server Name (Optional)", color = TextSecondary, fontSize = 11.sp) },
                            placeholder = { Text("SG SSH-WS VIP", color = TextMuted, fontSize = 11.sp) },
                            colors = fieldColors,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = sshHost,
                                onValueChange = { sshHost = it },
                                label = { Text("Host / IP", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("ssh.example.com", color = TextMuted, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.weight(1.7f)
                            )
                            OutlinedTextField(
                                value = sshPortText,
                                onValueChange = { sshPortText = it.filter { ch -> ch.isDigit() }.take(5) },
                                label = { Text("Port (1-65535)", color = TextSecondary, fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Quick Port Chips right below Port field
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Quick Port",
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
                                listOf("22", "80", "443", "2052", "2086", "8080", "8880").forEach { quickPort ->
                                    FilterChipButton(
                                        label = quickPort,
                                        selected = sshPortText == quickPort,
                                        onClick = { sshPortText = quickPort }
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = sshUser,
                                onValueChange = { sshUser = it },
                                label = { Text("Username", color = TextSecondary, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = sshPass,
                                onValueChange = { sshPass = it },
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
                                            contentDescription = "Toggle Password Visibility",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.weight(1.1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = sshHttpProxy,
                                onValueChange = { sshHttpProxy = it },
                                label = { Text("HTTP Proxy (Optional - IP:Port)", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("104.16.0.1:80", color = TextMuted, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = sshSni,
                                onValueChange = { sshSni = it },
                                label = { Text("SNI / Host", color = TextSecondary, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = sshPayload,
                            onValueChange = { sshPayload = it },
                            label = {
                                Text(
                                    "Payload (Custom HTTP Header)",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            },
                            colors = fieldColors,
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val cleanHost = sshHost.trim()
                                val port = sshPortText.toIntOrNull()
                                if (cleanHost.isBlank()) {
                                    formError = "Please enter SSH Host / IP"
                                    return@Button
                                }
                                if (port == null || port !in 1..65535) {
                                    formError = "Port must be between 1 and 65535"
                                    return@Button
                                }
                                val cleanUser = sshUser.trim().ifBlank { "root" }
                                val cleanProxy = sshHttpProxy.trim().ifBlank { null }
                                val node = ServerNode(
                                    id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                    name = sshName.trim().ifBlank { "SSH $cleanHost" },
                                    countryCode = editingNode?.countryCode ?: "sg",
                                    countryName = editingNode?.countryName ?: "SG",
                                    protocol = VpnProtocol.SSH_WS,
                                    host = cleanHost,
                                    port = port,
                                    password = "$cleanUser:${sshPass.trim()}",
                                    sni = sshSni.trim().ifBlank { null },
                                    path = "/",
                                    httpProxy = cleanProxy,
                                    customPayload = sshPayload.trim().ifBlank { null },
                                    subtitle = if (cleanProxy != null) {
                                        "SSH Proxy ($cleanProxy) • :$port"
                                    } else {
                                        "SSH Tunnel • :$port"
                                    },
                                    pingMs = editingNode?.pingMs ?: 42,
                                    isProtected = false,
                                    isCustom = true
                                )
                                onSaveServers(listOf(node))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                text = if (editingNode?.protocol == VpnProtocol.SSH_WS) "Update SSH" else "Save SSH",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // ============================================================
                    // TAB 3: SLOWDNS / UDP
                    // ============================================================
                    2 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChipButton(
                                label = "SlowDNS (dnstt)",
                                selected = tab2Mode == 0,
                                onClick = {
                                    tab2Mode = 0
                                    formError = null
                                }
                            )
                            FilterChipButton(
                                label = "ZIVPN UDP",
                                selected = tab2Mode == 1,
                                onClick = {
                                    tab2Mode = 1
                                    formError = null
                                }
                            )
                        }

                        if (tab2Mode == 0) {
                            OutlinedTextField(
                                value = slowDnsName,
                                onValueChange = { slowDnsName = it },
                                label = { Text("Server Name (Optional)", color = TextSecondary, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = slowDnsNameserver,
                                onValueChange = { slowDnsNameserver = it },
                                label = { Text("Nameserver (NS Domain)", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("ns1.example.com", color = TextMuted, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = slowDnsPublicKey,
                                onValueChange = { slowDnsPublicKey = it },
                                label = { Text("Public Key (Hex)", color = TextSecondary, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = slowDnsResolver,
                                onValueChange = { slowDnsResolver = it },
                                label = { Text("DNS Resolver (IP:53)", color = TextSecondary, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("8.8.8.8:53", "1.1.1.1:53", "9.9.9.9:53").forEach { dns ->
                                    FilterChipButton(
                                        label = dns,
                                        selected = slowDnsResolver == dns,
                                        onClick = { slowDnsResolver = dns }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = slowDnsSshHost,
                                    onValueChange = { slowDnsSshHost = it },
                                    label = { Text("SSH Host (Optional)", color = TextSecondary, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1.7f)
                                )
                                OutlinedTextField(
                                    value = slowDnsPortText,
                                    onValueChange = { slowDnsPortText = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = { Text("Port", color = TextSecondary, fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = slowDnsUser,
                                    onValueChange = { slowDnsUser = it },
                                    label = { Text("SSH Username", color = TextSecondary, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = slowDnsPass,
                                    onValueChange = { slowDnsPass = it },
                                    label = { Text("SSH Password", color = TextSecondary, fontSize = 11.sp) },
                                    visualTransformation = if (showSlowDnsPass) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showSlowDnsPass = !showSlowDnsPass }) {
                                            Icon(
                                                imageVector = if (showSlowDnsPass) {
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
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                            Button(
                                onClick = {
                                    val ns = slowDnsNameserver.trim()
                                    val pub = slowDnsPublicKey.trim()
                                    val port = slowDnsPortText.toIntOrNull()
                                    if (ns.isBlank() || pub.isBlank()) {
                                        formError = "SlowDNS requires Nameserver and Public Key"
                                        return@Button
                                    }
                                    if (port == null || port !in 1..65535) {
                                        formError = "Port must be between 1 and 65535"
                                        return@Button
                                    }
                                    val hostVal = slowDnsSshHost.trim().ifBlank { ns }
                                    val resolverVal = slowDnsResolver.trim().ifBlank { "1.1.1.1:53" }
                                    val userVal = slowDnsUser.trim().ifBlank { "root" }
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = slowDnsName.trim().ifBlank { "SlowDNS $ns" },
                                        countryCode = editingNode?.countryCode ?: "sg",
                                        countryName = editingNode?.countryName ?: "SG",
                                        protocol = VpnProtocol.SLOWDNS,
                                        host = hostVal,
                                        port = port,
                                        password = "$userVal:${slowDnsPass.trim()}",
                                        publicKey = pub,
                                        dnsServer = resolverVal,
                                        nameserver = ns,
                                        subtitle = "SlowDNS ($resolverVal) • :$port",
                                        pingMs = editingNode?.pingMs ?: 95,
                                        isProtected = false,
                                        isCustom = true
                                    )
                                    onSaveServers(listOf(node))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(
                                    text = if (editingNode?.protocol == VpnProtocol.SLOWDNS) "Update SlowDNS" else "Save SlowDNS",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = zivpnName,
                                onValueChange = { zivpnName = it },
                                label = { Text("Server Name (Optional)", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("SG ZIVPN UDP", color = TextMuted, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = zivpnHost,
                                    onValueChange = { zivpnHost = it },
                                    label = { Text("Host / IP", color = TextSecondary, fontSize = 11.sp) },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1.7f)
                                )
                                OutlinedTextField(
                                    value = zivpnPortText,
                                    onValueChange = { zivpnPortText = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = { Text("Port (1-65535)", color = TextSecondary, fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("5667", "443", "36712", "5300").forEach { quickPort ->
                                    FilterChipButton(
                                        label = quickPort,
                                        selected = zivpnPortText == quickPort,
                                        onClick = { zivpnPortText = quickPort }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = zivpnPassword,
                                onValueChange = { zivpnPassword = it },
                                label = { Text("Password / UDP Auth Key", color = TextSecondary, fontSize = 11.sp) },
                                visualTransformation = if (showZivpnPass) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showZivpnPass = !showZivpnPass }) {
                                        Icon(
                                            imageVector = if (showZivpnPass) {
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
                            OutlinedTextField(
                                value = zivpnObfs,
                                onValueChange = { zivpnObfs = it },
                                label = { Text("Obfs / SNI (Optional)", color = TextSecondary, fontSize = 11.sp) },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val cleanHost = zivpnHost.trim()
                                    val port = zivpnPortText.toIntOrNull()
                                    if (cleanHost.isBlank()) {
                                        formError = "Please enter Host / IP"
                                        return@Button
                                    }
                                    if (port == null || port !in 1..65535) {
                                        formError = "Port must be between 1 and 65535"
                                        return@Button
                                    }
                                    if (zivpnPassword.isBlank()) {
                                        formError = "Please enter ZIVPN UDP Password / Auth Key"
                                        return@Button
                                    }
                                    val node = ServerNode(
                                        id = editingNode?.id ?: "custom-${System.currentTimeMillis()}",
                                        name = zivpnName.trim().ifBlank { "ZIVPN $cleanHost" },
                                        countryCode = editingNode?.countryCode ?: "sg",
                                        countryName = editingNode?.countryName ?: "SG",
                                        protocol = VpnProtocol.ZIVPN_UDP,
                                        host = cleanHost,
                                        port = port,
                                        password = zivpnPassword.trim(),
                                        sni = zivpnObfs.trim().ifBlank { null },
                                        obfs = zivpnObfs.trim().ifBlank { null },
                                        subtitle = "ZIVPN UDP • :$port",
                                        pingMs = editingNode?.pingMs ?: 48,
                                        isProtected = false,
                                        isCustom = true
                                    )
                                    onSaveServers(listOf(node))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(
                                    text = if (editingNode?.protocol == VpnProtocol.ZIVPN_UDP) "Update ZIVPN UDP" else "Save ZIVPN UDP",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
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
