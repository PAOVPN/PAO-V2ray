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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    var selectedServer by remember { mutableStateOf(initialBundle.servers.first()) }
    var announcementVersion by remember { mutableStateOf(initialBundle.version) }
    var announcementText by remember { mutableStateOf(initialBundle.announcement) }
    var serverUpdateUrl by remember { mutableStateOf(repository.getServerUpdateUrl()) }

    var isUpdatingServers by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableStateOf(BottomTab.APP) }

    var isLogExpanded by remember { mutableStateOf(false) }
    var showServerSheet by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showSplitTunnelDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showTelegramDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    var bypassLan by remember { mutableStateOf(true) }
    var muxEnabled by remember { mutableStateOf(false) }
    var wakeLockEnabled by remember { mutableStateOf(true) }

    fun startVpnService() {
        val intent = Intent(context, PaoVpnService::class.java).apply {
            action = PaoVpnService.ACTION_START
            putExtra(PaoVpnService.EXTRA_SERVER_JSON, gson.toJson(selectedServer))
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
            updateStatusMessage = "Fetching servers.json from GitHub..."
            VpnRuntimeState.appendLog("INFO", "Fetching online server update: $urlToFetch")

            val result = repository.fetchOnlineServers(urlToFetch)
            result.onSuccess { bundle ->
                repository.setServerUpdateUrl(urlToFetch)
                serverUpdateUrl = urlToFetch
                servers = bundle.servers
                announcementVersion = bundle.version
                announcementText = bundle.announcement
                val matching = bundle.servers.firstOrNull { it.id == selectedServer.id }
                selectedServer = matching ?: bundle.servers.first()
                updateStatusMessage = "Updated ${bundle.servers.size} servers (${bundle.version})"
                VpnRuntimeState.appendLog("OK", "Online update applied: ${bundle.servers.size} nodes (${bundle.version})")
            }.onFailure { err ->
                val reason = err.localizedMessage ?: "Network unavailable"
                updateStatusMessage = "Offline mode active • $reason"
                if (!silentOnFailure) {
                    VpnRuntimeState.appendLog("WARN", "Server update failed ($reason) — using local cache")
                }
            }
            isUpdatingServers = false
        }
    }

    LaunchedEffect(Unit) {
        performOnlineServerUpdate(silentOnFailure = true)
    }

    fun toggleVpnConnection() {
        when (tunnelState) {
            TunnelState.DISCONNECTED -> {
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
                onImportConfig = { showImportDialog = true },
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
                protocolLabel = "${selectedServer.protocol.shortBadge} :${selectedServer.port}"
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
            onSelectServer = { node ->
                selectedServer = node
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

    if (showImportDialog) {
        ImportConfigDialog(
            onDismiss = { showImportDialog = false },
            onImport = { uri ->
                val custom = ServerNode(
                    id = "custom-${System.currentTimeMillis()}",
                    name = "Imported Custom Node",
                    countryCode = "sg",
                    countryName = "Custom",
                    protocol = when {
                        uri.startsWith("vmess://", true) -> VpnProtocol.VMESS
                        uri.startsWith("ss://", true) -> VpnProtocol.SHADOWSOCKS
                        uri.startsWith("ssh://", true) -> VpnProtocol.SSH_WS
                        else -> VpnProtocol.VLESS
                    },
                    host = "custom.paov2ray.net",
                    port = 443,
                    uuid = "imported-config",
                    subtitle = "Imported URI • Custom Config",
                    pingMs = 45,
                    isProtected = false
                )
                servers = listOf(custom) + servers
                selectedServer = custom
                showImportDialog = false
                VpnRuntimeState.appendLog("OK", "Imported custom profile (${custom.protocol.displayName})")
            }
        )
    }

    if (showSplitTunnelDialog) {
        SplitTunnelingDialog(onDismiss = { showSplitTunnelDialog = false })
    }

    if (showSettingsDialog) {
        SettingsDialog(
            updateUrl = serverUpdateUrl,
            bypassLan = bypassLan,
            muxEnabled = muxEnabled,
            wakeLockEnabled = wakeLockEnabled,
            onUpdateUrlSave = { newUrl ->
                repository.setServerUpdateUrl(newUrl)
                serverUpdateUrl = newUrl
                VpnRuntimeState.appendLog("INFO", "Updated server feed URL")
            },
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
            currentUrl = serverUpdateUrl,
            isUpdating = isUpdatingServers,
            statusMessage = updateStatusMessage,
            nodeCount = servers.size,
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
    onImportConfig: () -> Unit,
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
                    text = { Text("Import Config", color = TextPrimary) },
                    leadingIcon = {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = CyanBadge)
                    },
                    onClick = {
                        menuExpanded = false
                        onImportConfig()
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
    server: ServerNode,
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
                        text = server.name,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (server.isProtected) {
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
                    text = server.subtitle,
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
    selectedServer: ServerNode,
    onDismiss: () -> Unit,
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
            Text(
                text = "Select Server Node",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "VLESS • VMess • Shadowsocks • WebSocket • SSH-WS • SlowDNS",
                color = TextSecondary,
                fontSize = 12.sp
            )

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

            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(filteredServers, key = { it.id }) { node ->
                    val isSelected = node.id == selectedServer.id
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
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (node.isProtected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = LockBlue,
                                            modifier = Modifier.size(13.dp)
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
                                    append(node.host)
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
                                    Text(
                                        text = "${node.pingMs} ms",
                                        color = if (node.pingMs < 80) NeonGreen else ConnectingYellow,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(6.dp))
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
    currentUrl: String,
    isUpdating: Boolean,
    statusMessage: String?,
    nodeCount: Int,
    onFetchNow: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var urlInput by remember { mutableStateOf(currentUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Online Server Update", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Fetch remote servers.json from your GitHub Raw URL and cache offline in SharedPreferences.",
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("GitHub Raw JSON URL", color = TextSecondary, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                        Text("Downloading & parsing servers.json...", color = NeonGreen, fontSize = 12.sp)
                    }
                } else {
                    Text(
                        text = statusMessage ?: "Cached nodes available offline: $nodeCount",
                        color = CyanBadge,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onFetchNow(urlInput) },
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

@Composable
fun ImportConfigDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    var uriText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Import V2Ray / SSH Config", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Paste a vless://, vmess://, ss://, or ssh:// URI below.",
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = uriText,
                    onValueChange = { uriText = it },
                    placeholder = { Text("vless://uuid@host:443?...", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(uriText.ifBlank { "vless://imported@custom:443" }) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = BgDeep)
            ) {
                Text("Import", fontWeight = FontWeight.Bold)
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
    bypassLan: Boolean,
    muxEnabled: Boolean,
    wakeLockEnabled: Boolean,
    onUpdateUrlSave: (String) -> Unit,
    onBypassLanChange: (Boolean) -> Unit,
    onMuxChange: (Boolean) -> Unit,
    onWakeLockChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var urlDraft by remember { mutableStateOf(updateUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Xray Core & Feed Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("Server JSON Raw URL", color = TextSecondary, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
