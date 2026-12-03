import { useEffect, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  ClipboardPaste,
  Eye,
  EyeOff,
  FolderOpen,
  LayoutGrid,
  Link2,
  Loader2,
  Lock,
  Megaphone,
  MoreVertical,
  Pencil,
  Plus,
  Power,
  RefreshCw,
  Save,
  Send,
  Settings,
  Shield,
  SlidersHorizontal,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import {
  ConnectionState,
  DEFAULT_ANNOUNCEMENT,
  DEFAULT_UPDATE_URL,
  LogEntry,
  PROTOCOL_FILTERS,
  PROTOCOL_META,
  ServerNode,
  VpnProtocol,
  exportLockedConfig,
  formatBytes,
  importConfigText,
  parseSubscriptionPayload,
} from '../data/vpnServers';
import { CountryFlag } from './CountryFlag';

type BottomTab = 'app' | 'telegram' | 'update';
type ActiveModal =
  | null
  | 'servers'
  | 'custom'
  | 'update_url'
  | 'split'
  | 'settings'
  | 'telegram'
  | 'update';

type CustomSheetTab = 'link_file' | 'ssh' | 'slowdns_udp';
type Tab3Mode = 'slowdns' | 'zivpn';

const STORAGE_KEY_BUNDLE = 'pao_v2ray_sub_bundle_v4';
const STORAGE_KEY_CUSTOM = 'pao_v2ray_custom_servers_v2';
const STORAGE_KEY_URL = 'pao_v2ray_update_url_v3';
const STORAGE_KEY_SELECTED = 'pao_v2ray_selected_id_v1';

const DEFAULT_CUSTOM_PAYLOAD =
  'GET [path] HTTP/1.1[crlf]Host: [sni][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]';

function nowTime(): string {
  const d = new Date();
  return d.toTimeString().slice(0, 8);
}

interface CachedRemoteBundle {
  version: string;
  announcement: string;
  servers: ServerNode[];
}

function loadCustomServers(): ServerNode[] {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY_CUSTOM);
    if (raw) {
      const parsed = JSON.parse(raw) as ServerNode[];
      if (Array.isArray(parsed)) {
        return parsed.map((s) => ({ ...s, isCustom: true, isProtected: false }));
      }
    }
  } catch {
    // Ignore storage read errors
  }
  return [];
}

function persistCustomServers(list: ServerNode[]) {
  try {
    window.localStorage.setItem(STORAGE_KEY_CUSTOM, JSON.stringify(list));
  } catch {
    // Ignore storage quota errors
  }
}

function loadInitialRemoteBundle(customCount: number): CachedRemoteBundle {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY_BUNDLE);
    if (raw) {
      const parsed = JSON.parse(raw) as CachedRemoteBundle;
      if (parsed && Array.isArray(parsed.servers) && parsed.servers.length > 0) {
        return parsed;
      }
    }
  } catch {
    // Ignore storage read errors
  }
  return {
    version: 'READY',
    announcement:
      customCount > 0
        ? `${customCount} custom server(s) ready • Tap Update to sync subscription`
        : DEFAULT_ANNOUNCEMENT,
    servers: [],
  };
}

export function PaoVpnPhonePreview() {
  const initialCustom = loadCustomServers();
  const initialRemote = loadInitialRemoteBundle(initialCustom.length);
  const initialMerged = [...initialCustom, ...initialRemote.servers];

  const [remoteServers, setRemoteServers] = useState<ServerNode[]>(initialRemote.servers);
  const [customServers, setCustomServers] = useState<ServerNode[]>(initialCustom);
  const servers = [...customServers, ...remoteServers];

  const [selectedServer, setSelectedServer] = useState<ServerNode | null>(() => {
    try {
      const savedId = window.localStorage.getItem(STORAGE_KEY_SELECTED);
      if (savedId) {
        const match = initialMerged.find((s) => s.id === savedId);
        if (match) return match;
      }
    } catch {
      // Ignore
    }
    return initialMerged[0] ?? null;
  });

  const [announcementVersion, setAnnouncementVersion] = useState<string>(initialRemote.version);
  const [announcementText, setAnnouncementText] = useState<string>(initialRemote.announcement);
  const [updateUrl, setUpdateUrl] = useState<string>(() => {
    try {
      return window.localStorage.getItem(STORAGE_KEY_URL) || DEFAULT_UPDATE_URL;
    } catch {
      return DEFAULT_UPDATE_URL;
    }
  });
  const [urlDraft, setUrlDraft] = useState<string>(updateUrl);
  const [isUpdating, setIsUpdating] = useState(false);
  const [updateFeedback, setUpdateFeedback] = useState<string | null>(null);

  const [connectionState, setConnectionState] = useState<ConnectionState>('DISCONNECTED');

  const [totalDown, setTotalDown] = useState(0);
  const [totalUp, setTotalUp] = useState(0);
  const [speedDown, setSpeedDown] = useState(0);
  const [speedUp, setSpeedUp] = useState(0);

  const [logs, setLogs] = useState<LogEntry[]>([
    {
      id: 'init-1',
      timestamp: nowTime(),
      level: 'INFO',
      message: `Xray-core initialized • ${initialCustom.length} custom + ${initialRemote.servers.length} cached nodes`,
    },
  ]);
  const [logExpanded, setLogExpanded] = useState(false);

  const [menuOpen, setMenuOpen] = useState(false);
  const [activeModal, setActiveModal] = useState<ActiveModal>(null);
  const [protocolFilter, setProtocolFilter] = useState<'All' | VpnProtocol>('All');
  const [activeTab, setActiveTab] = useState<BottomTab>('app');

  // Add / Import / Edit Custom Server 3-tab Bottom Sheet state
  const [customTab, setCustomTab] = useState<CustomSheetTab>('link_file');
  const [editingNode, setEditingNode] = useState<ServerNode | null>(null);
  const [uriInput, setUriInput] = useState('');
  const [formError, setFormError] = useState<string | null>(null);
  const [statusNotice, setStatusNotice] = useState<string | null>(null);

  // V2Ray edit fields (when editing a VLESS/VMess/SS/Trojan node)
  const [v2rayName, setV2rayName] = useState('');
  const [v2rayHost, setV2rayHost] = useState('');
  const [v2rayPort, setV2rayPort] = useState('443');
  const [v2rayCred, setV2rayCred] = useState('');
  const [v2raySni, setV2raySni] = useState('');
  const [v2rayPath, setV2rayPath] = useState('/');

  // Tab 2: SSH Tunnel fields
  const [sshName, setSshName] = useState('');
  const [sshHost, setSshHost] = useState('');
  const [sshPort, setSshPort] = useState('80');
  const [sshUser, setSshUser] = useState('');
  const [sshPass, setSshPass] = useState('');
  const [showSshPass, setShowSshPass] = useState(false);
  const [sshHttpProxy, setSshHttpProxy] = useState('');
  const [sshSni, setSshSni] = useState('');
  const [sshPayload, setSshPayload] = useState(DEFAULT_CUSTOM_PAYLOAD);

  // Tab 3: SlowDNS / ZIVPN UDP fields
  const [tab3Mode, setTab3Mode] = useState<Tab3Mode>('slowdns');
  const [slowDnsName, setSlowDnsName] = useState('');
  const [slowDnsNs, setSlowDnsNs] = useState('');
  const [slowDnsPubKey, setSlowDnsPubKey] = useState('');
  const [slowDnsResolver, setSlowDnsResolver] = useState('1.1.1.1:53');
  const [slowDnsHost, setSlowDnsHost] = useState('');
  const [slowDnsPort, setSlowDnsPort] = useState('5300');
  const [slowDnsUser, setSlowDnsUser] = useState('');
  const [slowDnsPass, setSlowDnsPass] = useState('');
  const [showSlowDnsPass, setShowSlowDnsPass] = useState(false);

  const [zivpnName, setZivpnName] = useState('');
  const [zivpnHost, setZivpnHost] = useState('');
  const [zivpnPort, setZivpnPort] = useState('5667');
  const [zivpnPass, setZivpnPass] = useState('');
  const [showZivpnPass, setShowZivpnPass] = useState(false);
  const [zivpnObfs, setZivpnObfs] = useState('');

  // Split Tunneling & Settings toggles
  const [splitBanking, setSplitBanking] = useState(true);
  const [splitLan, setSplitLan] = useState(true);
  const [proxyBrowsers, setProxyBrowsers] = useState(true);
  const [bypassLan, setBypassLan] = useState(true);
  const [muxEnabled, setMuxEnabled] = useState(false);
  const [wakeLock, setWakeLock] = useState(true);

  const timersRef = useRef<number[]>([]);
  const logContainerRef = useRef<HTMLDivElement>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const appendLog = (level: LogEntry['level'], message: string) => {
    setLogs((prev) => [
      ...prev.slice(-80),
      {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        timestamp: nowTime(),
        level,
        message,
      },
    ]);
  };

  useEffect(() => {
    if (logExpanded && logContainerRef.current) {
      logContainerRef.current.scrollTop = logContainerRef.current.scrollHeight;
    }
  }, [logs, logExpanded]);

  useEffect(() => {
    if (connectionState !== 'CONNECTED') {
      setSpeedDown(0);
      setSpeedUp(0);
      return;
    }

    const interval = window.setInterval(() => {
      const dl = Math.floor(32000 + Math.random() * 520000);
      const ul = Math.floor(8000 + Math.random() * 110000);
      setSpeedDown(dl);
      setSpeedUp(ul);
      setTotalDown((prev) => prev + dl);
      setTotalUp((prev) => prev + ul);
    }, 1000);

    return () => window.clearInterval(interval);
  }, [connectionState]);

  useEffect(() => {
    return () => {
      timersRef.current.forEach((id) => window.clearTimeout(id));
    };
  }, []);

  const clearPendingTimers = () => {
    timersRef.current.forEach((id) => window.clearTimeout(id));
    timersRef.current = [];
  };

  const selectAndPersistNode = (node: ServerNode | null) => {
    setSelectedServer(node);
    try {
      if (node) {
        window.localStorage.setItem(STORAGE_KEY_SELECTED, node.id);
      } else {
        window.localStorage.removeItem(STORAGE_KEY_SELECTED);
      }
    } catch {
      // Ignore
    }
  };

  const saveUpdateUrl = (nextUrl: string): string => {
    const clean = nextUrl.trim() || DEFAULT_UPDATE_URL;
    setUpdateUrl(clean);
    setUrlDraft(clean);
    try {
      window.localStorage.setItem(STORAGE_KEY_URL, clean);
    } catch {
      // Ignore
    }
    return clean;
  };

  const handleOnlineUpdate = async (targetUrl: string) => {
    if (isUpdating) return;
    const cleanUrl = saveUpdateUrl(targetUrl);

    setIsUpdating(true);
    setUpdateFeedback('Fetching subscription feed...');
    appendLog('INFO', `Fetching subscription: ${cleanUrl}`);

    try {
      const response = await fetch(cleanUrl, { cache: 'no-store' });
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`);
      }
      const rawText = await response.text();
      const parsed = parseSubscriptionPayload(rawText);
      if (!parsed.ok) {
        throw new Error(parsed.error);
      }

      const bundle: CachedRemoteBundle = {
        version: parsed.version,
        announcement: parsed.announcement,
        servers: parsed.servers,
      };
      try {
        window.localStorage.setItem(STORAGE_KEY_BUNDLE, JSON.stringify(bundle));
      } catch {
        // Ignore storage quota errors
      }

      setRemoteServers(bundle.servers);
      setAnnouncementVersion(bundle.version);
      setAnnouncementText(bundle.announcement);
      const merged = [...customServers, ...bundle.servers];
      const match =
        (selectedServer && merged.find((s) => s.id === selectedServer.id)) ??
        merged[0] ??
        null;
      selectAndPersistNode(match);
      setUpdateFeedback(
        `Synced ${bundle.servers.length} remote + ${customServers.length} custom (${bundle.version})`
      );
      appendLog(
        'OK',
        `Subscription synced: ${bundle.servers.length} remote nodes (${customServers.length} custom preserved)`
      );
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Network error';
      setUpdateFeedback(`Update failed (${msg})`);
      appendLog('WARN', `Subscription update failed: ${msg}`);
    } finally {
      setIsUpdating(false);
    }
  };

  const openCustomServerModal = (tab: CustomSheetTab, nodeToEdit?: ServerNode) => {
    setFormError(null);
    setStatusNotice(null);
    setShowSshPass(false);
    setShowSlowDnsPass(false);
    setShowZivpnPass(false);

    if (nodeToEdit) {
      setEditingNode(nodeToEdit);
      if (nodeToEdit.protocolKey === 'ssh_ws') {
        setCustomTab('ssh');
        setSshName(nodeToEdit.name);
        setSshHost(nodeToEdit.host);
        setSshPort(String(nodeToEdit.port));
        const rawCred = nodeToEdit.password || '';
        const colon = rawCred.indexOf(':');
        setSshUser(colon >= 0 ? rawCred.slice(0, colon) : rawCred);
        setSshPass(colon >= 0 ? rawCred.slice(colon + 1) : '');
        setSshHttpProxy(nodeToEdit.httpProxy || '');
        setSshSni(nodeToEdit.sni || '');
        setSshPayload(nodeToEdit.customPayload || DEFAULT_CUSTOM_PAYLOAD);
      } else if (nodeToEdit.protocolKey === 'slowdns' || nodeToEdit.protocolKey === 'zivpn') {
        setCustomTab('slowdns_udp');
        if (nodeToEdit.protocolKey === 'zivpn') {
          setTab3Mode('zivpn');
          setZivpnName(nodeToEdit.name);
          setZivpnHost(nodeToEdit.host);
          setZivpnPort(String(nodeToEdit.port));
          setZivpnPass(nodeToEdit.password || '');
          setZivpnObfs(nodeToEdit.sni || nodeToEdit.obfs || '');
        } else {
          setTab3Mode('slowdns');
          setSlowDnsName(nodeToEdit.name);
          setSlowDnsNs(nodeToEdit.nameserver || '');
          setSlowDnsPubKey(nodeToEdit.publicKey || '');
          setSlowDnsResolver(nodeToEdit.dnsServer || '1.1.1.1:53');
          setSlowDnsHost(nodeToEdit.host);
          setSlowDnsPort(String(nodeToEdit.port));
          const rawCred = nodeToEdit.password || '';
          const colon = rawCred.indexOf(':');
          setSlowDnsUser(colon >= 0 ? rawCred.slice(0, colon) : rawCred);
          setSlowDnsPass(colon >= 0 ? rawCred.slice(colon + 1) : '');
        }
      } else {
        setCustomTab('link_file');
        setV2rayName(nodeToEdit.name);
        setV2rayHost(nodeToEdit.host);
        setV2rayPort(String(nodeToEdit.port));
        setV2rayCred(nodeToEdit.uuid || nodeToEdit.password || '');
        setV2raySni(nodeToEdit.sni || '');
        setV2rayPath(nodeToEdit.path || '/');
      }
    } else {
      setEditingNode(null);
      setCustomTab(tab);
      setUriInput('');
      setSshName('');
      setSshHost('');
      setSshPort('80');
      setSshUser('');
      setSshPass('');
      setSshHttpProxy('');
      setSshSni('');
      setSshPayload(DEFAULT_CUSTOM_PAYLOAD);
      setTab3Mode('slowdns');
      setSlowDnsName('');
      setSlowDnsNs('');
      setSlowDnsPubKey('');
      setSlowDnsResolver('1.1.1.1:53');
      setSlowDnsHost('');
      setSlowDnsPort('5300');
      setSlowDnsUser('');
      setSlowDnsPass('');
      setZivpnName('');
      setZivpnHost('');
      setZivpnPort('5667');
      setZivpnPass('');
      setZivpnObfs('');
    }
    setActiveModal('custom');
  };

  const saveCustomNodes = (nodesToSave: ServerNode[]) => {
    const normalized = nodesToSave.map((n) => ({
      ...n,
      isCustom: true,
    }));
    let nextCustom = [...customServers];
    [...normalized].reverse().forEach((entry) => {
      const idx = nextCustom.findIndex((s) => s.id === entry.id);
      if (idx >= 0) {
        nextCustom = nextCustom.map((s) => (s.id === entry.id ? entry : s));
      } else {
        nextCustom = [entry, ...nextCustom];
      }
    });

    setCustomServers(nextCustom);
    persistCustomServers(nextCustom);
    selectAndPersistNode(normalized[0]);
    setActiveModal(null);
    setEditingNode(null);
    appendLog(
      'OK',
      normalized.length === 1
        ? `Saved custom ${normalized[0].protocol} node: ${normalized[0].name}`
        : `Imported ${normalized.length} custom servers • Active: ${normalized[0].name}`
    );
  };

  const handleDeleteCustomNode = (node: ServerNode) => {
    const nextCustom = customServers.filter((s) => s.id !== node.id);
    setCustomServers(nextCustom);
    persistCustomServers(nextCustom);
    appendLog('WARN', `Deleted custom server: ${node.name}`);

    if (selectedServer?.id === node.id) {
      if (connectionState !== 'DISCONNECTED') {
        clearPendingTimers();
        setConnectionState('DISCONNECTED');
        setSpeedDown(0);
        setSpeedUp(0);
      }
      const nextMerged = [...nextCustom, ...remoteServers];
      selectAndPersistNode(nextMerged[0] ?? null);
    }
  };

  const handleConfigFileSelected = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    try {
      const text = await file.text();
      const imported = importConfigText(text);
      if (!imported.ok) {
        setFormError(imported.error);
        return;
      }
      saveCustomNodes(imported.nodes);
    } catch {
      setFormError('Failed to read selected config file');
    }
  };

  const handleCopyLockedNode = async (node: ServerNode) => {
    const locked = exportLockedConfig(node);
    try {
      await navigator.clipboard.writeText(locked);
      setStatusNotice(`Copied paolock:// for ${node.name}`);
      appendLog('OK', `Copied locked paolock:// config for ${node.name}`);
    } catch {
      setUriInput(locked);
      setStatusNotice('Clipboard blocked — placed paolock:// in link box');
    }
  };

  const handleDownloadPaoFile = (node: ServerNode) => {
    const locked = exportLockedConfig(node);
    const blob = new Blob([locked], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    const cleanName = node.name.toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '') || 'pao_config';
    a.href = url;
    a.download = `${cleanName}.pao`;
    a.click();
    URL.revokeObjectURL(url);
    setStatusNotice(`Exported ${cleanName}.pao`);
    appendLog('OK', `Exported locked file: ${cleanName}.pao`);
  };

  const handlePasteClipboard = async (target: 'uri' | 'url') => {
    try {
      const text = (await navigator.clipboard.readText()).trim();
      if (!text) {
        if (target === 'uri') setFormError('Clipboard is empty');
        return;
      }
      if (target === 'uri') {
        setUriInput(text);
        setFormError(null);
      } else {
        setUrlDraft(text);
      }
    } catch {
      if (target === 'uri') {
        setFormError('Clipboard read blocked by browser — paste directly into box');
      }
    }
  };

  const handleTogglePower = () => {
    if (connectionState === 'DISCONNECTED') {
      if (!selectedServer) {
        appendLog('WARN', 'No server selected. Tap + Add or Update to load servers first.');
        setActiveModal('servers');
        return;
      }
      clearPendingTimers();
      setConnectionState('CONNECTING');
      setTotalDown(0);
      setTotalUp(0);
      appendLog(
        'CORE',
        `Initializing ${selectedServer.protocol} engine -> ${selectedServer.host}:${selectedServer.port}`
      );

      const activeNode = selectedServer;
      const t1 = window.setTimeout(() => {
        if (activeNode.protocolKey === 'ssh_ws') {
          appendLog(
            'CORE',
            activeNode.httpProxy
              ? `VpnService.protect(socket) -> HTTP Proxy ${activeNode.httpProxy} -> ${activeNode.host}:${activeNode.port}`
              : activeNode.port === 22 && !activeNode.customPayload
                ? `VpnService.protect(socket) -> Direct SSH ${activeNode.host}:22`
                : `VpnService.protect(socket) -> WS/Payload Handshake (SNI: ${activeNode.sni || activeNode.host})`
          );
          appendLog('INFO', 'JSch authenticated -> SOCKS5 dynamic tunnel on 127.0.0.1:10808');
        } else if (activeNode.protocolKey === 'slowdns') {
          const dns = (activeNode.dnsServer || '1.1.1.1').split(':')[0];
          appendLog(
            'CORE',
            `SlowDnsTunnel: VpnService.protect(udpSocket) :5353 -> ${dns}:53`
          );
          appendLog(
            'CORE',
            `libdnstt.so (${activeNode.nameserver || 'ns'}) -> 127.0.0.1:7000 -> JSch SOCKS5 :10808`
          );
        } else {
          appendLog(
            'INFO',
            `ConfigGenerator built ${activeNode.protocol} Xray JSON (SOCKS5 127.0.0.1:10808, net=${activeNode.transport || 'tcp'}, sec=${activeNode.security || 'none'})`
          );
          appendLog('CORE', 'AndroidLibXrayLite startLoop(config, 0) listening on 127.0.0.1:10808');
        }
      }, 550);

      const t2 = window.setTimeout(() => {
        appendLog(
          'INFO',
          'VpnService.Builder (10.0.0.2/24, DNS 1.1.1.1/8.8.8.8, addDisallowedApplication) -> TProxyService (hev-socks5-tunnel)'
        );
        setConnectionState('CONNECTED');
        appendLog(
          'OK',
          `Connected to ${activeNode.name} (${activeNode.protocol} :${activeNode.port}) • hev-socks5-tunnel active`
        );
      }, 1350);

      timersRef.current.push(t1, t2);
    } else {
      clearPendingTimers();
      setConnectionState('DISCONNECTED');
      setSpeedDown(0);
      setSpeedUp(0);
      appendLog('WARN', 'Stopped TProxyService, Xray/SSH/SlowDNS & closed TUN fd');
    }
  };

  const handleSelectServer = (node: ServerNode) => {
    selectAndPersistNode(node);
    setActiveModal(null);
    appendLog('INFO', `Selected node: ${node.name} (${node.protocol} :${node.port})`);
    if (connectionState !== 'DISCONNECTED') {
      clearPendingTimers();
      setConnectionState('DISCONNECTED');
      appendLog('WARN', 'Active session closed on node switch');
    }
  };

  const accentHex =
    connectionState === 'CONNECTED'
      ? '#00E676'
      : connectionState === 'CONNECTING'
        ? '#FFD60A'
        : '#FF3B30';

  const statusText =
    connectionState === 'CONNECTED'
      ? 'CONNECTED'
      : connectionState === 'CONNECTING'
        ? 'CONNECTING...'
        : 'DISCONNECTED';

  const innerPowerText =
    connectionState === 'CONNECTED'
      ? 'CONNECTED'
      : connectionState === 'CONNECTING'
        ? 'CONNECTING'
        : 'TAP START';

  const logStatusWord =
    connectionState === 'CONNECTED'
      ? 'Connected'
      : connectionState === 'CONNECTING'
        ? 'Connecting'
        : 'Disconnected';

  const latestLog = logs[logs.length - 1];

  const filteredServers =
    protocolFilter === 'All'
      ? servers
      : servers.filter((srv) => srv.protocol === protocolFilter);

  return (
    <div className="relative mx-auto w-full max-w-[390px] h-[790px] rounded-[40px] border-[6px] border-[#1E2936] bg-[#0B1015] shadow-2xl shadow-black/70 overflow-hidden flex flex-col select-none">
      {/* Simulated Android Status Bar */}
      <div className="px-6 pt-2.5 pb-1 flex items-center justify-between text-[11px] font-medium text-slate-400 bg-[#0B1015] shrink-0">
        <span className="font-mono tabular-nums">09:41</span>
        <div className="w-20 h-4 rounded-full bg-[#131B24] border border-[#1F2B38]" />
        <span className="font-mono text-[10px]">5G · 94%</span>
      </div>

      {/* 2. Top Header */}
      <header className="relative px-4 py-2.5 flex items-center justify-between bg-[#0B1015] shrink-0 z-20">
        <div className="flex items-center gap-2.5 min-w-0">
          <div className="w-10 h-10 rounded-xl bg-[#00E676]/15 border border-[#00E676]/35 flex items-center justify-center shrink-0">
            <Shield className="w-5 h-5 text-[#00E676]" />
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <h1 className="text-[15px] font-extrabold text-slate-50 tracking-tight truncate">
                PAO V2Ray NET
              </h1>
              <span className="px-1.5 py-0.5 rounded-[5px] bg-[#00B8D4]/15 border border-[#00B8D4]/50 text-[#00B8D4] text-[9px] font-bold tracking-wider shrink-0">
                NO ADS
              </span>
            </div>
            <p className="text-[11px] text-slate-400 truncate">
              Xray Core • VLESS / VMess / SSH / SlowDNS
            </p>
          </div>
        </div>

        {/* 3-dot Overflow Menu */}
        <div className="relative shrink-0">
          <button
            type="button"
            aria-label="More Options"
            onClick={() => setMenuOpen((o) => !o)}
            className="w-10 h-10 rounded-full flex items-center justify-center text-slate-200 hover:bg-[#131B24] transition-colors"
          >
            <MoreVertical className="w-5 h-5" />
          </button>

          {menuOpen && (
            <>
              <div className="fixed inset-0 z-20" onClick={() => setMenuOpen(false)} />
              <div className="absolute right-0 top-11 z-30 w-52 rounded-xl bg-[#18222D] border border-[#1F2B38] shadow-xl py-1.5">
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
                    openCustomServerModal('ssh');
                  }}
                  className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                >
                  <Plus className="w-4 h-4 text-[#00E676]" />
                  <span>Add Custom Server</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
                    openCustomServerModal('link_file');
                  }}
                  className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                >
                  <Upload className="w-4 h-4 text-[#00B8D4]" />
                  <span>Import Link / File</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
                    setUrlDraft(updateUrl);
                    setActiveModal('update_url');
                  }}
                  className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                >
                  <Link2 className="w-4 h-4 text-[#00B8D4]" />
                  <span>Server Update URL</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
                    setActiveModal('split');
                  }}
                  className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                >
                  <SlidersHorizontal className="w-4 h-4 text-[#00E676]" />
                  <span>Split Tunneling</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
                    setUrlDraft(updateUrl);
                    setActiveModal('settings');
                  }}
                  className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                >
                  <Settings className="w-4 h-4 text-slate-400" />
                  <span>Settings</span>
                </button>
              </div>
            </>
          )}
        </div>
      </header>

      {/* Main Content Area */}
      <div className="flex-1 px-4 pt-1.5 pb-2 flex flex-col min-h-0 overflow-hidden">
        {/* 3. Announcement Bar */}
        <div className="w-full rounded-[14px] bg-[#131B24] border border-[#1F2B38] overflow-hidden shrink-0">
          <div className="px-3 py-2.5 flex items-center gap-2.5">
            <span className="px-2 py-0.5 rounded-full bg-[#00E676] text-[#0B1015] text-[10px] font-extrabold shrink-0">
              {announcementVersion}
            </span>
            <Megaphone className="w-4 h-4 text-[#00E676] shrink-0" />
            <div className="flex-1 overflow-hidden">
              <div className="animate-marquee text-xs font-medium text-slate-100">
                <span className="pr-10">{announcementText}</span>
                <span className="pr-10" aria-hidden="true">
                  {announcementText}
                </span>
              </div>
            </div>
          </div>
          {isUpdating && (
            <div className="h-0.5 w-full bg-[#1F2B38] overflow-hidden">
              <div className="h-full w-1/2 bg-[#00E676] animate-pulse" />
            </div>
          )}
        </div>

        {/* 4. Live Traffic & Protocol Card */}
        <div className="mt-3 w-full rounded-2xl bg-[#131B24] border border-[#1F2B38] px-3.5 py-3 flex items-center justify-between gap-2 shrink-0">
          <div className="flex items-center gap-2 min-w-0">
            <div className="w-8 h-8 rounded-full bg-[#00E676]/12 flex items-center justify-center shrink-0">
              <ArrowDown className="w-4 h-4 text-[#00E676]" />
            </div>
            <div className="min-w-0">
              <div className="text-[13px] font-bold font-mono tabular-nums text-slate-100 leading-tight">
                {formatBytes(totalDown)}
              </div>
              <div className="text-[11px] font-mono tabular-nums text-slate-400 leading-tight mt-0.5">
                {formatBytes(speedDown)}/s
              </div>
            </div>
          </div>

          <div className="flex items-center gap-2 min-w-0">
            <div className="w-8 h-8 rounded-full bg-[#00B8D4]/12 flex items-center justify-center shrink-0">
              <ArrowUp className="w-4 h-4 text-[#00B8D4]" />
            </div>
            <div className="min-w-0">
              <div className="text-[13px] font-bold font-mono tabular-nums text-slate-100 leading-tight">
                {formatBytes(totalUp)}
              </div>
              <div className="text-[11px] font-mono tabular-nums text-slate-400 leading-tight mt-0.5">
                {formatBytes(speedUp)}/s
              </div>
            </div>
          </div>

          <div className="px-2.5 py-1.5 rounded-full border border-[#00B8D4] bg-[#00B8D4]/10 text-[#00B8D4] text-[11px] font-bold font-mono whitespace-nowrap shrink-0">
            {selectedServer ? `${selectedServer.badgeLabel} :${selectedServer.port}` : 'NO NODE'}
          </div>
        </div>

        {/* 5. Server Node Selector Card */}
        <button
          type="button"
          onClick={() => setActiveModal('servers')}
          className="mt-3 w-full rounded-2xl bg-[#131B24] border border-[#1F2B38] hover:border-[#00E676]/40 px-3.5 py-3 flex items-center gap-3 text-left transition-colors shrink-0"
        >
          {selectedServer ? (
            <CountryFlag
              countryCode={selectedServer.countryCode}
              countryName={selectedServer.countryName}
              sizeClass="w-11 h-11"
            />
          ) : (
            <div className="w-11 h-11 rounded-full bg-[#18222D] border border-[#1F2B38] flex items-center justify-center shrink-0">
              <Plus className="w-5 h-5 text-[#00B8D4]" />
            </div>
          )}

          <div className="flex-1 min-w-0">
            <div className="text-[10px] font-bold tracking-wider text-[#00B8D4]">
              SERVER NODE
            </div>
            <div className="flex items-center gap-1.5 mt-0.5">
              <span className="text-[15px] font-bold text-slate-50 truncate">
                {selectedServer?.name || 'No Server Selected'}
              </span>
              {selectedServer?.isProtected && (
                <Lock className="w-3.5 h-3.5 text-[#2979FF] shrink-0" />
              )}
              {selectedServer?.isCustom && (
                <span className="text-[10px] font-bold text-[#00E676] shrink-0">
                  · Custom
                </span>
              )}
            </div>
            <div className="text-xs text-slate-400 truncate mt-0.5">
              {selectedServer?.subtitle || 'Tap + Add to import or Update to sync'}
            </div>
          </div>

          <div className="w-8 h-8 rounded-full bg-[#00E676]/12 flex items-center justify-center shrink-0">
            <ChevronDown className="w-5 h-5 text-[#00E676]" />
          </div>
        </button>

        {/* 6. Center Power Button */}
        <div className="flex-1 flex flex-col items-center justify-center min-h-[210px] py-2">
          <div className="relative w-44 h-44 flex items-center justify-center">
            <div
              className="absolute inset-0 rounded-full transition-all duration-300"
              style={{
                background: `radial-gradient(circle, ${accentHex}38 0%, ${accentHex}10 52%, transparent 72%)`,
              }}
            />

            <div
              className={`absolute inset-3 rounded-full transition-colors duration-300 ${
                connectionState === 'CONNECTING' ? 'animate-spin' : ''
              }`}
              style={{
                border:
                  connectionState === 'CONNECTING'
                    ? `4px solid ${accentHex}33`
                    : `4px solid ${accentHex}`,
                borderTopColor: accentHex,
                boxShadow: `0 0 24px ${accentHex}44`,
              }}
            />

            <button
              type="button"
              onClick={handleTogglePower}
              className="relative w-[124px] h-[124px] rounded-full bg-[#131B24] flex flex-col items-center justify-center transition-transform active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#00E676]"
              style={{
                border: `1.5px solid ${accentHex}88`,
              }}
            >
              <Power
                className="w-10 h-10 transition-colors duration-300"
                style={{ color: accentHex }}
              />
              <span className="mt-1.5 text-[11px] font-extrabold tracking-widest text-slate-100">
                {innerPowerText}
              </span>
            </button>
          </div>

          <div
            className="mt-2.5 text-[15px] font-extrabold tracking-widest transition-colors duration-300"
            style={{ color: accentHex }}
          >
            {statusText}
          </div>
          <p className="mt-1 text-[11px] text-slate-400 text-center">
            Ad-Free • Unlimited • Tap power button to connect
          </p>
        </div>
      </div>

      {/* 7. Expandable Connection Log Bar */}
      <div className="px-3 pb-1.5 shrink-0">
        <div className="rounded-[14px] bg-[#131B24] border border-[#1F2B38] overflow-hidden">
          <div className="flex items-center">
            <button
              type="button"
              onClick={() => setLogExpanded((v) => !v)}
              className="flex-1 px-3 py-2.5 flex items-center gap-2.5 text-left min-w-0 hover:bg-[#18222D]/60 transition-colors"
            >
              <span
                className="w-2 h-2 rounded-full shrink-0"
                style={{ backgroundColor: accentHex }}
              />
              <div className="flex-1 min-w-0">
                <div className="text-xs font-semibold text-slate-100 truncate">
                  {logStatusWord} • Connection Log ({logs.length})
                </div>
                <div className="text-[10px] font-mono text-slate-400 truncate">
                  [{latestLog.timestamp}] {latestLog.message}
                </div>
              </div>
              {logExpanded ? (
                <ChevronDown className="w-4 h-4 text-slate-400 shrink-0" />
              ) : (
                <ChevronUp className="w-4 h-4 text-slate-400 shrink-0" />
              )}
            </button>

            {logExpanded && (
              <button
                type="button"
                aria-label="Clear Logs"
                onClick={() => {
                  setLogs([
                    {
                      id: `clr-${Date.now()}`,
                      timestamp: nowTime(),
                      level: 'INFO',
                      message: 'Log buffer cleared',
                    },
                  ]);
                }}
                className="px-2.5 py-2.5 text-slate-400 hover:text-slate-100 transition-colors"
              >
                <Trash2 className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          {logExpanded && (
            <div
              ref={logContainerRef}
              className="border-t border-[#1F2B38] bg-[#080C10] px-3 py-2 max-h-36 overflow-y-auto dark-scroll space-y-1 font-mono text-[10px]"
            >
              {logs.map((entry) => {
                const colorClass =
                  entry.level === 'OK'
                    ? 'text-[#00E676]'
                    : entry.level === 'WARN'
                      ? 'text-[#FF3B30]'
                      : entry.level === 'CORE'
                        ? 'text-[#00B8D4]'
                        : 'text-slate-400';

                return (
                  <div key={entry.id} className={`${colorClass} leading-relaxed`}>
                    [{entry.timestamp}] [{entry.level}] {entry.message}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* 8. Bottom Navigation Bar */}
      <nav className="bg-[#131B24] border-t border-[#1F2B38] px-2 h-16 grid grid-cols-3 items-center shrink-0">
        <button
          type="button"
          onClick={() => {
            setActiveTab('app');
            setActiveModal(null);
          }}
          className={`flex flex-col items-center justify-center gap-1 py-1.5 rounded-xl transition-colors ${
            activeTab === 'app' ? 'text-[#00E676]' : 'text-slate-400 hover:text-slate-200'
          }`}
        >
          <LayoutGrid className="w-5 h-5" />
          <span className="text-[11px] font-semibold">App</span>
        </button>

        <button
          type="button"
          onClick={() => {
            setActiveTab('telegram');
            setActiveModal('telegram');
          }}
          className={`flex flex-col items-center justify-center gap-1 py-1.5 rounded-xl transition-colors ${
            activeTab === 'telegram' ? 'text-[#00E676]' : 'text-slate-400 hover:text-slate-200'
          }`}
        >
          <Send className="w-5 h-5" />
          <span className="text-[11px] font-semibold">Telegram</span>
        </button>

        <button
          type="button"
          onClick={() => {
            setActiveTab('update');
            setUrlDraft(updateUrl);
            setActiveModal('update');
            handleOnlineUpdate(updateUrl);
          }}
          className={`flex flex-col items-center justify-center gap-1 py-1.5 rounded-xl transition-colors ${
            activeTab === 'update' ? 'text-[#00E676]' : 'text-slate-400 hover:text-slate-200'
          }`}
        >
          {isUpdating ? (
            <Loader2 className="w-5 h-5 animate-spin text-[#00E676]" />
          ) : (
            <RefreshCw className="w-5 h-5" />
          )}
          <span className="text-[11px] font-semibold">Update</span>
        </button>
      </nav>

      {/* Server Selection BottomSheet */}
      {activeModal === 'servers' && (
        <div className="absolute inset-0 z-40 bg-black/70 backdrop-blur-[2px] flex flex-col justify-end">
          <div className="flex-1" onClick={() => setActiveModal(null)} />
          <div className="rounded-t-3xl bg-[#0B1015] border-t border-[#1F2B38] px-4 pt-3 pb-6 max-h-[82%] flex flex-col">
            <div className="w-10 h-1 rounded-full bg-[#1F2B38] mx-auto mb-3" />

            <div className="flex items-start justify-between gap-2">
              <div className="min-w-0">
                <h2 className="text-base font-bold text-slate-50">Select Server Node</h2>
                <p className="text-[11px] text-slate-400 truncate">
                  VLESS · VMess · Shadowsocks · SSH-WS · SlowDNS
                </p>
              </div>
              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  aria-label="Add Custom Server"
                  onClick={() => openCustomServerModal('link_file')}
                  className="h-8 px-2.5 rounded-full bg-[#00E676]/15 border border-[#00E676]/60 flex items-center gap-1 text-[#00E676] text-xs font-bold hover:bg-[#00E676]/25 whitespace-nowrap"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Add</span>
                </button>
                <button
                  type="button"
                  aria-label="Close Server Selector"
                  onClick={() => setActiveModal(null)}
                  className="w-8 h-8 rounded-full bg-[#131B24] border border-[#1F2B38] flex items-center justify-center text-slate-300 hover:text-white"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
            </div>

            <div className="mt-3 flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1.5">
              {PROTOCOL_FILTERS.map((proto) => {
                const isSelected = protocolFilter === proto;
                return (
                  <button
                    key={proto}
                    type="button"
                    onClick={() => setProtocolFilter(proto)}
                    className={`px-3 py-1 rounded-full text-[11px] font-bold whitespace-nowrap transition-colors ${
                      isSelected
                        ? 'bg-[#00E676] text-[#0B1015]'
                        : 'bg-[#131B24] text-slate-400 border border-[#1F2B38] hover:text-slate-200'
                    }`}
                  >
                    {proto}
                  </button>
                );
              })}
            </div>

            <div className="mt-2.5 flex-1 overflow-y-auto dark-scroll space-y-2.5 pr-0.5">
              {filteredServers.length === 0 ? (
                <div className="rounded-[14px] bg-[#131B24] border border-[#1F2B38] px-4 py-8 text-center">
                  <div className="text-sm font-bold text-slate-100">
                    {servers.length === 0 ? 'No Servers Loaded' : 'No Matching Servers'}
                  </div>
                  <p className="mt-1.5 text-xs text-slate-400 leading-relaxed">
                    {servers.length === 0
                      ? 'Tap + Add above to paste vless://, vmess://, ss:// links or tap Update in the bottom bar to sync your subscription URL.'
                      : `No servers found for ${protocolFilter}. Switch filter to All.`}
                  </p>
                </div>
              ) : (
                filteredServers.map((node) => {
                  const isCurrent = selectedServer !== null && node.id === selectedServer.id;
                  const endpointMeta = [
                    node.host,
                    node.sni ? `SNI: ${node.sni}` : null,
                    node.path ? `Path: ${node.path}` : null,
                    node.nameserver ? `NS: ${node.nameserver}` : null,
                    node.dnsServer ? `DNS: ${node.dnsServer}` : null,
                  ]
                    .filter(Boolean)
                    .join(' · ');

                  return (
                    <div
                      key={node.id}
                      role="button"
                      tabIndex={0}
                      onClick={() => handleSelectServer(node)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' || e.key === ' ') handleSelectServer(node);
                      }}
                      className={`w-full rounded-[14px] p-3 flex items-center gap-3 text-left transition-colors cursor-pointer ${
                        isCurrent
                          ? 'bg-[#18222D] border-[1.5px] border-[#00E676]'
                          : 'bg-[#131B24] border border-[#1F2B38] hover:border-slate-600'
                      }`}
                    >
                      <CountryFlag
                        countryCode={node.countryCode}
                        countryName={node.countryName}
                        sizeClass="w-10 h-10"
                      />

                      <div className="flex-1 min-w-0">
                        <div className="flex items-center gap-1.5">
                          <span className="text-[13px] font-bold text-slate-50 truncate">
                            {node.name}
                          </span>
                          {node.isProtected && (
                            <Lock className="w-3 h-3 text-[#2979FF] shrink-0" />
                          )}
                          {node.isCustom && (
                            <span className="text-[10px] font-bold text-[#00E676] shrink-0">
                              · Custom
                            </span>
                          )}
                        </div>
                        <div className="text-[11px] text-slate-400 truncate mt-0.5">
                          {node.subtitle}
                        </div>
                        <div className="text-[10px] font-mono text-slate-500 truncate mt-0.5">
                          {endpointMeta}
                        </div>
                      </div>

                      <div className="flex flex-col items-end shrink-0">
                        <span className="px-2 py-0.5 rounded-full border border-[#00B8D4]/70 text-[#00B8D4] text-[10px] font-bold font-mono">
                          {node.badgeLabel} :{node.port}
                        </span>
                        <div className="mt-1 flex items-center gap-1.5">
                          {node.isCustom ? (
                            <>
                              <button
                                type="button"
                                aria-label="Lock & Copy paolock://"
                                onClick={(e) => {
                                  e.stopPropagation();
                                  void handleCopyLockedNode(node);
                                }}
                                className="p-1 rounded text-[#2979FF] hover:bg-[#1F2B38]"
                              >
                                <Lock className="w-3.5 h-3.5" />
                              </button>
                              <button
                                type="button"
                                aria-label="Edit Custom Server"
                                onClick={(e) => {
                                  e.stopPropagation();
                                  openCustomServerModal('link_file', node);
                                }}
                                className="p-1 rounded text-[#00B8D4] hover:bg-[#1F2B38]"
                              >
                                <Pencil className="w-3.5 h-3.5" />
                              </button>
                              <button
                                type="button"
                                aria-label="Delete Custom Server"
                                onClick={(e) => {
                                  e.stopPropagation();
                                  handleDeleteCustomNode(node);
                                }}
                                className="p-1 rounded text-[#FF3B30] hover:bg-[#1F2B38]"
                              >
                                <Trash2 className="w-3.5 h-3.5" />
                              </button>
                            </>
                          ) : (
                            <span className="text-[11px] font-mono tabular-nums text-[#00B8D4]">
                              {node.pingMs > 0 ? `${node.pingMs} ms` : 'SUB'}
                            </span>
                          )}
                          {isCurrent && (
                            <CheckCircle2 className="w-3.5 h-3.5 text-[#00E676]" />
                          )}
                        </div>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </div>
        </div>
      )}

      {/* 3-Tab Add / Import Server BottomSheet */}
      {activeModal === 'custom' && (
        <div className="absolute inset-0 z-40 bg-black/75 backdrop-blur-[2px] flex flex-col justify-end">
          <div className="flex-1" onClick={() => setActiveModal(null)} />
          <div className="rounded-t-3xl bg-[#0B1015] border-t border-[#1F2B38] px-4 pt-3 pb-5 max-h-[88%] flex flex-col">
            <div className="w-10 h-1 rounded-full bg-[#1F2B38] mx-auto mb-3 shrink-0" />

            <div className="flex items-start justify-between gap-2 shrink-0">
              <div className="min-w-0">
                <h2 className="text-base font-bold text-slate-50">
                  {editingNode ? 'Edit Server Configuration' : 'Add / Import Server'}
                </h2>
                <p className="text-[11px] text-slate-400 truncate">
                  V2Ray Links · .pao/.vip/.txt · SSH Tunnel · SlowDNS / ZIVPN
                </p>
              </div>
              <button
                type="button"
                aria-label="Close Add Import Sheet"
                onClick={() => setActiveModal(null)}
                className="w-8 h-8 rounded-full bg-[#131B24] border border-[#1F2B38] flex items-center justify-center text-slate-300 hover:text-white shrink-0"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* 3-Tab Switcher */}
            <div className="mt-3 grid grid-cols-3 gap-1 p-1 rounded-xl bg-[#131B24] border border-[#1F2B38] shrink-0">
              {(
                [
                  ['link_file', 'Link / File'],
                  ['ssh', 'SSH Tunnel'],
                  ['slowdns_udp', 'SlowDNS / UDP'],
                ] as Array<[CustomSheetTab, string]>
              ).map(([tabKey, label]) => (
                <button
                  key={tabKey}
                  type="button"
                  onClick={() => {
                    setCustomTab(tabKey);
                    setFormError(null);
                    setStatusNotice(null);
                  }}
                  className={`py-2 px-1.5 rounded-lg text-[11px] font-bold transition-colors truncate ${
                    customTab === tabKey
                      ? 'bg-[#00E676] text-[#0B1015]'
                      : 'text-slate-400 hover:text-slate-200'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>

            <input
              ref={fileInputRef}
              type="file"
              accept=".pao,.vip,.txt,.json"
              onChange={handleConfigFileSelected}
              className="hidden"
            />

            <div className="mt-3 flex-1 overflow-y-auto dark-scroll pr-0.5 space-y-2.5">
              {customTab === 'link_file' && (
                <>
                  {editingNode &&
                  ['vless', 'vmess', 'shadowsocks', 'ws', 'trojan'].includes(editingNode.protocolKey) ? (
                    <>
                      <div className="text-xs font-bold text-[#00B8D4]">
                        Editing {editingNode.protocol} Node
                      </div>
                      <input
                        type="text"
                        value={v2rayName}
                        onChange={(e) => setV2rayName(e.target.value)}
                        placeholder="Server Name"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs text-slate-100"
                      />
                      <div className="grid grid-cols-3 gap-2">
                        <input
                          type="text"
                          value={v2rayHost}
                          onChange={(e) => setV2rayHost(e.target.value)}
                          placeholder="Host / IP"
                          className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100"
                        />
                        <input
                          type="text"
                          value={v2rayPort}
                          onChange={(e) => setV2rayPort(e.target.value.replace(/\D/g, '').slice(0, 5))}
                          placeholder="Port"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100"
                        />
                      </div>
                      <input
                        type="text"
                        value={v2rayCred}
                        onChange={(e) => setV2rayCred(e.target.value)}
                        placeholder="UUID / Password"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100"
                      />
                      <div className="grid grid-cols-2 gap-2">
                        <input
                          type="text"
                          value={v2raySni}
                          onChange={(e) => setV2raySni(e.target.value)}
                          placeholder="SNI / Host"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100"
                        />
                        <input
                          type="text"
                          value={v2rayPath}
                          onChange={(e) => setV2rayPath(e.target.value)}
                          placeholder="WS Path"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100"
                        />
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          const cleanHost = v2rayHost.trim();
                          const port = Number(v2rayPort);
                          if (!cleanHost) {
                            setFormError('Host / IP is required');
                            return;
                          }
                          if (!port || port < 1 || port > 65535) {
                            setFormError('Port must be between 1 and 65535');
                            return;
                          }
                          const isSecretPass =
                            editingNode.protocolKey === 'shadowsocks' ||
                            editingNode.protocolKey === 'trojan';
                          saveCustomNodes([
                            {
                              ...editingNode,
                              name: v2rayName.trim() || editingNode.name,
                              host: cleanHost,
                              port,
                              uuid: isSecretPass ? editingNode.uuid : v2rayCred.trim(),
                              password: isSecretPass ? v2rayCred.trim() : editingNode.password,
                              sni: v2raySni.trim() || undefined,
                              path: v2rayPath.trim() || undefined,
                              subtitle: `Custom ${editingNode.protocol} • :${port}`,
                              info: `Custom ${editingNode.protocol} • :${port}`,
                            },
                          ]);
                        }}
                        className="w-full py-2.5 rounded-xl bg-[#00E676] text-[#0B1015] text-xs font-extrabold"
                      >
                        Update Node
                      </button>
                    </>
                  ) : (
                    <>
                      <p className="text-[11px] text-slate-400 leading-relaxed">
                        Paste <span className="font-mono text-slate-200">vless://</span>,{' '}
                        <span className="font-mono text-slate-200">vmess://</span>,{' '}
                        <span className="font-mono text-slate-200">ss://</span>,{' '}
                        <span className="font-mono text-slate-200">ssh://</span>,{' '}
                        <span className="font-mono text-slate-200">zivpn://</span>, or encrypted{' '}
                        <span className="font-mono text-slate-200">paolock://</span> links.
                      </p>
                      <textarea
                        rows={4}
                        value={uriInput}
                        onChange={(e) => {
                          setUriInput(e.target.value);
                          setFormError(null);
                        }}
                        placeholder="vless://uuid@host:443?type=ws&security=tls&sni=cdn.host#Node&#10;paolock://..."
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none p-2.5 text-[11px] font-mono text-slate-100 placeholder:text-slate-600"
                      />
                      <div className="grid grid-cols-5 gap-2">
                        <button
                          type="button"
                          onClick={() => handlePasteClipboard('uri')}
                          className="col-span-2 py-2 rounded-xl border border-[#1F2B38] bg-[#131B24] hover:border-[#00B8D4] text-xs font-semibold text-slate-200 flex items-center justify-center gap-1.5"
                        >
                          <ClipboardPaste className="w-3.5 h-3.5 text-[#00B8D4]" />
                          <span>Paste</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            const res = importConfigText(uriInput);
                            if (!res.ok) {
                              setFormError(res.error);
                              return;
                            }
                            saveCustomNodes(res.nodes);
                          }}
                          className="col-span-3 py-2 rounded-xl bg-[#00E676] text-[#0B1015] text-xs font-extrabold"
                        >
                          Import &amp; Save
                        </button>
                      </div>

                      <button
                        type="button"
                        onClick={() => {
                          setFormError(null);
                          fileInputRef.current?.click();
                        }}
                        className="w-full py-2.5 rounded-xl border border-[#00B8D4]/60 bg-[#131B24] hover:bg-[#18222D] text-xs font-bold text-[#00B8D4] flex items-center justify-center gap-2"
                      >
                        <FolderOpen className="w-4 h-4" />
                        <span>Import Config File (.pao / .vip / .txt)</span>
                      </button>

                      {selectedServer && (
                        <div className="pt-2 border-t border-[#1F2B38]">
                          <div className="text-[10px] font-semibold text-slate-400 mb-1.5">
                            Lock / Export Active Node ({selectedServer.name})
                          </div>
                          <div className="grid grid-cols-2 gap-2">
                            <button
                              type="button"
                              onClick={() => void handleCopyLockedNode(selectedServer)}
                              className="py-2 rounded-xl border border-[#2979FF]/55 bg-[#131B24] text-[11px] font-semibold text-slate-200 flex items-center justify-center gap-1.5"
                            >
                              <Lock className="w-3.5 h-3.5 text-[#2979FF]" />
                              <span>Copy paolock://</span>
                            </button>
                            <button
                              type="button"
                              onClick={() => handleDownloadPaoFile(selectedServer)}
                              className="py-2 rounded-xl border border-[#1F2B38] bg-[#131B24] text-[11px] font-semibold text-slate-200 flex items-center justify-center gap-1.5"
                            >
                              <Save className="w-3.5 h-3.5 text-[#00E676]" />
                              <span>Export .pao</span>
                            </button>
                          </div>
                        </div>
                      )}
                    </>
                  )}
                </>
              )}

              {customTab === 'ssh' && (
                <>
                  <input
                    type="text"
                    value={sshName}
                    onChange={(e) => setSshName(e.target.value)}
                    placeholder="Server Name (Optional)"
                    className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs text-slate-100 placeholder:text-slate-600"
                  />
                  <div className="grid grid-cols-3 gap-2">
                    <input
                      type="text"
                      value={sshHost}
                      onChange={(e) => setSshHost(e.target.value)}
                      placeholder="Host / IP"
                      className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                    />
                    <input
                      type="text"
                      value={sshPort}
                      onChange={(e) => setSshPort(e.target.value.replace(/\D/g, '').slice(0, 5))}
                      placeholder="Port"
                      className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                    />
                  </div>

                  {/* Quick Port Chips */}
                  <div>
                    <div className="text-[10px] font-semibold text-slate-400 mb-1">
                      Quick Port
                    </div>
                    <div className="flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1">
                      {['22', '80', '443', '2052', '2086', '8080', '8880'].map((qp) => (
                        <button
                          key={qp}
                          type="button"
                          onClick={() => setSshPort(qp)}
                          className={`px-2.5 py-1 rounded-full text-[10px] font-bold font-mono whitespace-nowrap transition-colors ${
                            sshPort === qp
                              ? 'bg-[#00E676] text-[#0B1015]'
                              : 'bg-[#131B24] text-slate-300 border border-[#1F2B38] hover:border-[#00E676]/50'
                          }`}
                        >
                          {qp}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="text"
                      value={sshUser}
                      onChange={(e) => setSshUser(e.target.value)}
                      placeholder="Username"
                      className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                    />
                    <div className="relative">
                      <input
                        type={showSshPass ? 'text' : 'password'}
                        value={sshPass}
                        onChange={(e) => setSshPass(e.target.value)}
                        placeholder="Password"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none pl-3 pr-8 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />
                      <button
                        type="button"
                        aria-label="Toggle SSH Password"
                        onClick={() => setShowSshPass((v) => !v)}
                        className="absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                      >
                        {showSshPass ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                      </button>
                    </div>
                  </div>

                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="text"
                      value={sshHttpProxy}
                      onChange={(e) => setSshHttpProxy(e.target.value)}
                      placeholder="HTTP Proxy (IP:Port)"
                      className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-[11px] font-mono text-slate-100 placeholder:text-slate-600"
                    />
                    <input
                      type="text"
                      value={sshSni}
                      onChange={(e) => setSshSni(e.target.value)}
                      placeholder="SNI / Host (Optional)"
                      className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-[11px] font-mono text-slate-100 placeholder:text-slate-600"
                    />
                  </div>

                  <label className="block text-[10px] font-semibold text-slate-400">
                    Payload (Custom HTTP Header)
                  </label>
                  <textarea
                    rows={3}
                    value={sshPayload}
                    onChange={(e) => setSshPayload(e.target.value)}
                    className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none p-2.5 text-[10px] font-mono text-slate-100"
                  />

                  <button
                    type="button"
                    onClick={() => {
                      const cleanHost = sshHost.trim();
                      const port = Number(sshPort);
                      if (!cleanHost) {
                        setFormError('Please enter SSH Host / IP.');
                        return;
                      }
                      if (!port || port < 1 || port > 65535) {
                        setFormError('Port must be between 1 and 65535.');
                        return;
                      }
                      const cleanProxy = sshHttpProxy.trim() || undefined;
                      const node: ServerNode = {
                        id: editingNode?.id || `custom-${Date.now()}`,
                        name: sshName.trim() || `SSH ${cleanHost}`,
                        countryCode: editingNode?.countryCode || 'sg',
                        countryName: editingNode?.countryName || 'SG',
                        protocol: 'SSH WebSocket',
                        protocolKey: 'ssh_ws',
                        badgeLabel: 'SSH-WS',
                        port,
                        host: cleanHost,
                        password: `${sshUser.trim() || 'root'}:${sshPass.trim()}`,
                        sni: sshSni.trim() || undefined,
                        path: '/',
                        httpProxy: cleanProxy,
                        customPayload: sshPayload.trim() || undefined,
                        subtitle: cleanProxy ? `SSH Proxy (${cleanProxy}) • :${port}` : `SSH Tunnel • :${port}`,
                        info: cleanProxy ? `SSH Proxy (${cleanProxy}) • :${port}` : `SSH Tunnel • :${port}`,
                        pingMs: 40,
                        isProtected: false,
                        isCustom: true,
                      };
                      saveCustomNodes([node]);
                    }}
                    className="w-full py-2.5 rounded-xl bg-[#00E676] text-[#0B1015] text-xs font-extrabold"
                  >
                    {editingNode?.protocolKey === 'ssh_ws' ? 'Update SSH' : 'Save SSH'}
                  </button>
                </>
              )}

              {customTab === 'slowdns_udp' && (
                <>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        setTab3Mode('slowdns');
                        setFormError(null);
                      }}
                      className={`px-3 py-1 rounded-full text-[11px] font-bold ${
                        tab3Mode === 'slowdns'
                          ? 'bg-[#00E676] text-[#0B1015]'
                          : 'bg-[#131B24] text-slate-400 border border-[#1F2B38]'
                      }`}
                    >
                      SlowDNS (dnstt)
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setTab3Mode('zivpn');
                        setFormError(null);
                      }}
                      className={`px-3 py-1 rounded-full text-[11px] font-bold ${
                        tab3Mode === 'zivpn'
                          ? 'bg-[#00E676] text-[#0B1015]'
                          : 'bg-[#131B24] text-slate-400 border border-[#1F2B38]'
                      }`}
                    >
                      ZIVPN UDP
                    </button>
                  </div>

                  {tab3Mode === 'slowdns' ? (
                    <>
                      <input
                        type="text"
                        value={slowDnsName}
                        onChange={(e) => setSlowDnsName(e.target.value)}
                        placeholder="Server Name (Optional)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs text-slate-100 placeholder:text-slate-600"
                      />
                      <input
                        type="text"
                        value={slowDnsNs}
                        onChange={(e) => setSlowDnsNs(e.target.value)}
                        placeholder="Nameserver (e.g. ns1.example.com)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />
                      <input
                        type="text"
                        value={slowDnsPubKey}
                        onChange={(e) => setSlowDnsPubKey(e.target.value)}
                        placeholder="Public Key (Hex)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />
                      <input
                        type="text"
                        value={slowDnsResolver}
                        onChange={(e) => setSlowDnsResolver(e.target.value)}
                        placeholder="DNS Resolver (1.1.1.1:53)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />
                      <div className="flex items-center gap-1.5">
                        {['8.8.8.8:53', '1.1.1.1:53', '9.9.9.9:53'].map((dns) => (
                          <button
                            key={dns}
                            type="button"
                            onClick={() => setSlowDnsResolver(dns)}
                            className={`px-2.5 py-1 rounded-full text-[10px] font-bold font-mono ${
                              slowDnsResolver === dns
                                ? 'bg-[#00B8D4] text-[#0B1015]'
                                : 'bg-[#131B24] text-slate-400 border border-[#1F2B38]'
                            }`}
                          >
                            {dns}
                          </button>
                        ))}
                      </div>
                      <div className="grid grid-cols-3 gap-2">
                        <input
                          type="text"
                          value={slowDnsHost}
                          onChange={(e) => setSlowDnsHost(e.target.value)}
                          placeholder="SSH Host (Opt)"
                          className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <input
                          type="text"
                          value={slowDnsPort}
                          onChange={(e) => setSlowDnsPort(e.target.value.replace(/\D/g, '').slice(0, 5))}
                          placeholder="Port"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                      </div>
                      <div className="grid grid-cols-2 gap-2">
                        <input
                          type="text"
                          value={slowDnsUser}
                          onChange={(e) => setSlowDnsUser(e.target.value)}
                          placeholder="SSH Username"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <div className="relative">
                          <input
                            type={showSlowDnsPass ? 'text' : 'password'}
                            value={slowDnsPass}
                            onChange={(e) => setSlowDnsPass(e.target.value)}
                            placeholder="SSH Password"
                            className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none pl-3 pr-8 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <button
                            type="button"
                            aria-label="Toggle SlowDNS Password"
                            onClick={() => setShowSlowDnsPass((v) => !v)}
                            className="absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                          >
                            {showSlowDnsPass ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                          </button>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          const ns = slowDnsNs.trim();
                          const pub = slowDnsPubKey.trim();
                          const port = Number(slowDnsPort);
                          if (!ns || !pub) {
                            setFormError('SlowDNS requires Nameserver and Public Key.');
                            return;
                          }
                          if (!port || port < 1 || port > 65535) {
                            setFormError('Port must be between 1 and 65535.');
                            return;
                          }
                          const resolver = slowDnsResolver.trim() || '1.1.1.1:53';
                          saveCustomNodes([
                            {
                              id: editingNode?.id || `custom-${Date.now()}`,
                              name: slowDnsName.trim() || `SlowDNS ${ns}`,
                              countryCode: editingNode?.countryCode || 'sg',
                              countryName: editingNode?.countryName || 'SG',
                              protocol: 'SlowDNS',
                              protocolKey: 'slowdns',
                              badgeLabel: 'SlowDNS',
                              port,
                              host: slowDnsHost.trim() || ns,
                              password: `${slowDnsUser.trim() || 'root'}:${slowDnsPass.trim()}`,
                              publicKey: pub,
                              dnsServer: resolver,
                              nameserver: ns,
                              subtitle: `SlowDNS (${resolver}) • :${port}`,
                              info: `SlowDNS (${resolver}) • :${port}`,
                              pingMs: 95,
                              isProtected: false,
                              isCustom: true,
                            },
                          ]);
                        }}
                        className="w-full py-2.5 rounded-xl bg-[#00E676] text-[#0B1015] text-xs font-extrabold"
                      >
                        {editingNode?.protocolKey === 'slowdns' ? 'Update SlowDNS' : 'Save SlowDNS'}
                      </button>
                    </>
                  ) : (
                    <>
                      <input
                        type="text"
                        value={zivpnName}
                        onChange={(e) => setZivpnName(e.target.value)}
                        placeholder="Server Name (Optional)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs text-slate-100 placeholder:text-slate-600"
                      />
                      <div className="grid grid-cols-3 gap-2">
                        <input
                          type="text"
                          value={zivpnHost}
                          onChange={(e) => setZivpnHost(e.target.value)}
                          placeholder="Host / IP"
                          className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <input
                          type="text"
                          value={zivpnPort}
                          onChange={(e) => setZivpnPort(e.target.value.replace(/\D/g, '').slice(0, 5))}
                          placeholder="Port"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                      </div>
                      <div className="flex items-center gap-1.5">
                        {['5667', '443', '36712', '5300'].map((qp) => (
                          <button
                            key={qp}
                            type="button"
                            onClick={() => setZivpnPort(qp)}
                            className={`px-2.5 py-1 rounded-full text-[10px] font-bold font-mono ${
                              zivpnPort === qp
                                ? 'bg-[#00E676] text-[#0B1015]'
                                : 'bg-[#131B24] text-slate-300 border border-[#1F2B38]'
                            }`}
                          >
                            {qp}
                          </button>
                        ))}
                      </div>
                      <div className="relative">
                        <input
                          type={showZivpnPass ? 'text' : 'password'}
                          value={zivpnPass}
                          onChange={(e) => setZivpnPass(e.target.value)}
                          placeholder="Password / UDP Auth Key"
                          className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none pl-3 pr-8 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <button
                          type="button"
                          aria-label="Toggle ZIVPN Password"
                          onClick={() => setShowZivpnPass((v) => !v)}
                          className="absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                        >
                          {showZivpnPass ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                        </button>
                      </div>
                      <input
                        type="text"
                        value={zivpnObfs}
                        onChange={(e) => setZivpnObfs(e.target.value)}
                        placeholder="Obfs / SNI (Optional)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />
                      <button
                        type="button"
                        onClick={() => {
                          const cleanHost = zivpnHost.trim();
                          const port = Number(zivpnPort);
                          if (!cleanHost) {
                            setFormError('Please enter Host / IP.');
                            return;
                          }
                          if (!port || port < 1 || port > 65535) {
                            setFormError('Port must be between 1 and 65535.');
                            return;
                          }
                          if (!zivpnPass.trim()) {
                            setFormError('Please enter ZIVPN UDP Password / Auth Key.');
                            return;
                          }
                          saveCustomNodes([
                            {
                              id: editingNode?.id || `custom-${Date.now()}`,
                              name: zivpnName.trim() || `ZIVPN ${cleanHost}`,
                              countryCode: editingNode?.countryCode || 'sg',
                              countryName: editingNode?.countryName || 'SG',
                              protocol: 'ZIVPN UDP',
                              protocolKey: 'zivpn',
                              badgeLabel: 'ZIVPN',
                              port,
                              host: cleanHost,
                              password: zivpnPass.trim(),
                              sni: zivpnObfs.trim() || undefined,
                              obfs: zivpnObfs.trim() || undefined,
                              subtitle: `ZIVPN UDP • :${port}`,
                              info: `ZIVPN UDP • :${port}`,
                              pingMs: 48,
                              isProtected: false,
                              isCustom: true,
                            },
                          ]);
                        }}
                        className="w-full py-2.5 rounded-xl bg-[#00E676] text-[#0B1015] text-xs font-extrabold"
                      >
                        {editingNode?.protocolKey === 'zivpn' ? 'Update ZIVPN UDP' : 'Save ZIVPN UDP'}
                      </button>
                    </>
                  )}
                </>
              )}

              {statusNotice && (
                <div className="text-[11px] font-semibold text-[#00E676]">{statusNotice}</div>
              )}
              {formError && (
                <div className="text-[11px] font-semibold text-[#FF3B30]">{formError}</div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Overflow & Tab Modals */}
      {activeModal && activeModal !== 'servers' && activeModal !== 'custom' && (
        <div className="absolute inset-0 z-40 bg-black/75 backdrop-blur-[2px] flex items-center justify-center p-4">
          <div className="w-full rounded-2xl bg-[#131B24] border border-[#1F2B38] p-4 shadow-2xl max-h-[88%] flex flex-col">
            {(activeModal === 'update' || activeModal === 'update_url') && (
              <>
                <h3 className="text-sm font-bold text-slate-50">
                  {activeModal === 'update_url' ? 'Server Update URL' : 'Online Server Update'}
                </h3>
                <p className="text-xs text-slate-400 mt-1 leading-relaxed">
                  Paste or edit your JSON, Base64, or URI subscription URL. Custom imported servers stay preserved on update.
                </p>

                <label className="block mt-3 text-[10px] font-semibold text-slate-400">
                  Subscription / Raw JSON URL
                </label>
                <input
                  type="text"
                  value={urlDraft}
                  onChange={(e) => setUrlDraft(e.target.value)}
                  className="mt-1 w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-[11px] font-mono text-slate-100"
                />

                <div className="mt-2 grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => handlePasteClipboard('url')}
                    className="px-2.5 py-1.5 rounded-lg border border-[#1F2B38] bg-[#0B1015] text-[11px] font-medium text-slate-200 flex items-center justify-center gap-1.5 hover:border-[#00B8D4]"
                  >
                    <ClipboardPaste className="w-3.5 h-3.5 text-[#00B8D4]" />
                    <span>Paste URL</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => setUrlDraft(DEFAULT_UPDATE_URL)}
                    className="px-2.5 py-1.5 rounded-lg border border-[#1F2B38] bg-[#0B1015] text-[11px] font-medium text-slate-300 hover:text-white"
                  >
                    Reset Default
                  </button>
                </div>

                <div className="mt-3 min-h-[24px] flex items-center gap-2 text-xs font-mono">
                  {isUpdating ? (
                    <>
                      <Loader2 className="w-4 h-4 animate-spin text-[#00E676] shrink-0" />
                      <span className="text-[#00E676]">
                        Downloading &amp; parsing subscription...
                      </span>
                    </>
                  ) : (
                    <span className="text-[#00B8D4] truncate">
                      {updateFeedback || `Total nodes: ${servers.length} (${customServers.length} custom)`}
                    </span>
                  )}
                </div>

                <div className="mt-4 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setActiveModal(null);
                      setActiveTab('app');
                    }}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400 hover:text-slate-200"
                  >
                    Close
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      saveUpdateUrl(urlDraft);
                      appendLog('INFO', 'Saved Server Update URL');
                      setActiveModal(null);
                      setActiveTab('app');
                    }}
                    className="px-3 py-1.5 rounded-lg text-xs font-bold border border-[#00B8D4]/60 text-[#00B8D4]"
                  >
                    Save URL
                  </button>
                  <button
                    type="button"
                    disabled={isUpdating}
                    onClick={() => handleOnlineUpdate(urlDraft)}
                    className="px-3.5 py-1.5 rounded-lg text-xs font-bold bg-[#00E676] text-[#0B1015] disabled:opacity-50"
                  >
                    {isUpdating ? 'Updating...' : 'Update Now'}
                  </button>
                </div>
              </>
            )}

            {activeModal === 'split' && (
              <>
                <h3 className="text-sm font-bold text-slate-50">Split Tunneling</h3>
                <div className="mt-3 space-y-3">
                  <ToggleRow
                    label="Bypass Banking Apps"
                    checked={splitBanking}
                    onChange={setSplitBanking}
                  />
                  <ToggleRow
                    label="Bypass Local Network"
                    checked={splitLan}
                    onChange={setSplitLan}
                  />
                  <ToggleRow
                    label="Proxy Browsers & Social"
                    checked={proxyBrowsers}
                    onChange={setProxyBrowsers}
                  />
                </div>
                <div className="mt-4 flex justify-end">
                  <button
                    type="button"
                    onClick={() => setActiveModal(null)}
                    className="px-4 py-1.5 rounded-lg text-xs font-bold text-[#00E676]"
                  >
                    Done
                  </button>
                </div>
              </>
            )}

            {activeModal === 'settings' && (
              <>
                <h3 className="text-sm font-bold text-slate-50">
                  Xray Core &amp; Feed Settings
                </h3>
                <label className="block mt-3 text-[10px] font-semibold text-slate-400">
                  Server Update URL (GitHub Raw)
                </label>
                <input
                  type="text"
                  value={urlDraft}
                  onChange={(e) => setUrlDraft(e.target.value)}
                  className="mt-1 w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-[11px] font-mono text-slate-100"
                />
                <div className="mt-2 grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => handlePasteClipboard('url')}
                    className="px-2.5 py-1.5 rounded-lg border border-[#1F2B38] bg-[#0B1015] text-[11px] font-medium text-slate-200"
                  >
                    Paste URL
                  </button>
                  <button
                    type="button"
                    disabled={isUpdating}
                    onClick={() => handleOnlineUpdate(urlDraft)}
                    className="px-2.5 py-1.5 rounded-lg bg-[#00B8D4] text-[#0B1015] text-[11px] font-bold disabled:opacity-50"
                  >
                    {isUpdating ? 'Updating...' : 'Update Now'}
                  </button>
                </div>
                {updateFeedback && (
                  <div className="mt-2 text-[10px] font-mono text-[#00B8D4] truncate">
                    {updateFeedback}
                  </div>
                )}
                <div className="mt-3 pt-3 border-t border-[#1F2B38] space-y-3">
                  <ToggleRow
                    label="Bypass LAN & Private IP"
                    checked={bypassLan}
                    onChange={setBypassLan}
                  />
                  <ToggleRow
                    label="Enable Mux.Cool Concurrency"
                    checked={muxEnabled}
                    onChange={setMuxEnabled}
                  />
                  <ToggleRow
                    label="CPU WakeLock in Tunnel"
                    checked={wakeLock}
                    onChange={setWakeLock}
                  />
                </div>
                <div className="mt-4 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setActiveModal(null)}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400"
                  >
                    Close
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      saveUpdateUrl(urlDraft);
                      appendLog('INFO', 'Saved Server Update URL');
                      setActiveModal(null);
                    }}
                    className="px-4 py-1.5 rounded-lg text-xs font-bold text-[#00E676]"
                  >
                    Save
                  </button>
                </div>
              </>
            )}

            {activeModal === 'telegram' && (
              <>
                <h3 className="text-sm font-bold text-slate-50">
                  PAO V2Ray NET Telegram
                </h3>
                <p className="text-xs text-slate-400 mt-1.5 leading-relaxed">
                  Official channel @paov2raynet shares daily VLESS, VMess, Shadowsocks,
                  SSH WebSocket &amp; SlowDNS configs with zero ads.
                </p>
                <div className="mt-4 flex justify-end">
                  <button
                    type="button"
                    onClick={() => {
                      setActiveModal(null);
                      setActiveTab('app');
                    }}
                    className="px-4 py-1.5 rounded-lg text-xs font-bold text-[#00E676]"
                  >
                    Close
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

function ToggleRow({
  label,
  checked,
  onChange,
}: {
  label: string;
  checked: boolean;
  onChange: (next: boolean) => void;
}) {
  return (
    <div className="flex items-center justify-between gap-3">
      <span className="text-xs text-slate-200">{label}</span>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`w-10 h-5 rounded-full p-0.5 transition-colors ${
          checked ? 'bg-[#00E676]' : 'bg-[#0B1015] border border-[#1F2B38]'
        }`}
      >
        <div
          className={`w-4 h-4 rounded-full transition-transform ${
            checked ? 'translate-x-5 bg-[#0B1015]' : 'translate-x-0 bg-slate-400'
          }`}
        />
      </button>
    </div>
  );
}
