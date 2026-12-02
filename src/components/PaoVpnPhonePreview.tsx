import { useEffect, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  ClipboardPaste,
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
  JsonProtocolKey,
  LogEntry,
  MOCK_SERVERS,
  PROTOCOL_FILTERS,
  PROTOCOL_META,
  RemoteServerConfigPayload,
  SAMPLE_SERVERS_PAYLOAD,
  ServerNode,
  VpnProtocol,
  formatBytes,
  mapRemotePayloadToServers,
  parseShareUri,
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

type ManualProtocolKey = 'vless' | 'vmess' | 'shadowsocks' | 'ssh_ws' | 'slowdns' | 'trojan';

const STORAGE_KEY_BUNDLE = 'pao_v2ray_cached_servers_v3';
const STORAGE_KEY_CUSTOM = 'pao_v2ray_custom_servers_v1';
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

function loadInitialRemoteBundle(): CachedRemoteBundle {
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
    version: 'v1',
    announcement: DEFAULT_ANNOUNCEMENT,
    servers: MOCK_SERVERS,
  };
}

export function PaoVpnPhonePreview() {
  const initialRemote = loadInitialRemoteBundle();
  const initialCustom = loadCustomServers();
  const initialMerged = [...initialCustom, ...initialRemote.servers];

  const [remoteServers, setRemoteServers] = useState<ServerNode[]>(initialRemote.servers);
  const [customServers, setCustomServers] = useState<ServerNode[]>(initialCustom);
  const servers = [...customServers, ...remoteServers];

  const [selectedServer, setSelectedServer] = useState<ServerNode>(() => {
    try {
      const savedId = window.localStorage.getItem(STORAGE_KEY_SELECTED);
      if (savedId) {
        const match = initialMerged.find((s) => s.id === savedId);
        if (match) return match;
      }
    } catch {
      // Ignore
    }
    return initialMerged[0];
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

  // Add / Import / Edit Custom Server state
  const [customTab, setCustomTab] = useState<'uri' | 'manual'>('manual');
  const [editingNodeId, setEditingNodeId] = useState<string | null>(null);
  const [uriInput, setUriInput] = useState('');
  const [formError, setFormError] = useState<string | null>(null);

  const [formProtocol, setFormProtocol] = useState<ManualProtocolKey>('vless');
  const [formName, setFormName] = useState('');
  const [formCountry, setFormCountry] = useState('sg');
  const [formHost, setFormHost] = useState('');
  const [formPort, setFormPort] = useState('443');
  const [formUuid, setFormUuid] = useState('');
  const [formTransport, setFormTransport] = useState<'ws' | 'tcp' | 'grpc'>('ws');
  const [formSecurity, setFormSecurity] = useState<'tls' | 'reality' | 'none'>('tls');
  const [formSni, setFormSni] = useState('');
  const [formPath, setFormPath] = useState('/');
  const [formPubKey, setFormPubKey] = useState('');
  const [formSsMethod, setFormSsMethod] = useState('2022-blake3-aes-256-gcm');
  const [formSsPassword, setFormSsPassword] = useState('');
  const [formSshUser, setFormSshUser] = useState('');
  const [formSshPass, setFormSshPass] = useState('');
  const [formCustomPayload, setFormCustomPayload] = useState(DEFAULT_CUSTOM_PAYLOAD);
  const [formDnsServer, setFormDnsServer] = useState('1.1.1.1:53');
  const [formNameserver, setFormNameserver] = useState('');

  // Split Tunneling & Settings toggles
  const [splitBanking, setSplitBanking] = useState(true);
  const [splitLan, setSplitLan] = useState(true);
  const [proxyBrowsers, setProxyBrowsers] = useState(true);
  const [bypassLan, setBypassLan] = useState(true);
  const [muxEnabled, setMuxEnabled] = useState(false);
  const [wakeLock, setWakeLock] = useState(true);

  const timersRef = useRef<number[]>([]);
  const logContainerRef = useRef<HTMLDivElement>(null);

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

  const selectAndPersistNode = (node: ServerNode) => {
    setSelectedServer(node);
    try {
      window.localStorage.setItem(STORAGE_KEY_SELECTED, node.id);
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

  const applyServerBundle = (payload: RemoteServerConfigPayload, sourceLabel: string) => {
    const mapped = mapRemotePayloadToServers(payload);
    if (mapped.length === 0) return;

    const bundle: CachedRemoteBundle = {
      version: payload.version || 'v2',
      announcement: payload.announcement || DEFAULT_ANNOUNCEMENT,
      servers: mapped,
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
    const match = merged.find((s) => s.id === selectedServer.id) ?? merged[0];
    selectAndPersistNode(match);
    setUpdateFeedback(`Synced ${bundle.servers.length} remote + ${customServers.length} custom (${bundle.version}) • ${sourceLabel}`);
    appendLog('OK', `Server update applied (${bundle.servers.length} remote nodes • custom preserved)`);
  };

  const handleOnlineUpdate = async (targetUrl: string) => {
    if (isUpdating) return;
    const cleanUrl = saveUpdateUrl(targetUrl);

    setIsUpdating(true);
    setUpdateFeedback('Fetching servers.json...');
    appendLog('INFO', `Fetching online config: ${cleanUrl}`);

    try {
      const response = await fetch(cleanUrl, { cache: 'no-store' });
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`);
      }
      const json = (await response.json()) as RemoteServerConfigPayload;
      if (!json || !Array.isArray(json.servers) || json.servers.length === 0) {
        throw new Error('Invalid servers.json schema');
      }
      applyServerBundle(json, 'Live GitHub Raw');
    } catch (err) {
      if (cleanUrl === DEFAULT_UPDATE_URL) {
        applyServerBundle(SAMPLE_SERVERS_PAYLOAD, 'Saved to offline cache');
      } else {
        const msg = err instanceof Error ? err.message : 'Network error';
        setUpdateFeedback(`Fetch failed (${msg}) • Using offline cache`);
        appendLog('WARN', `Online update failed (${msg}) — offline cache preserved`);
      }
    } finally {
      setIsUpdating(false);
    }
  };

  const openCustomServerModal = (mode: 'uri' | 'manual', nodeToEdit?: ServerNode) => {
    setFormError(null);
    if (nodeToEdit) {
      setEditingNodeId(nodeToEdit.id);
      setCustomTab('manual');
      const protoKey: ManualProtocolKey =
        nodeToEdit.protocolKey === 'ws' ? 'vless' : (nodeToEdit.protocolKey as ManualProtocolKey);
      setFormProtocol(protoKey);
      setFormName(nodeToEdit.name);
      setFormCountry(nodeToEdit.countryCode || 'sg');
      setFormHost(nodeToEdit.host);
      setFormPort(String(nodeToEdit.port));
      setFormUuid(nodeToEdit.uuid || '');
      setFormTransport((nodeToEdit.transport as 'ws' | 'tcp' | 'grpc') || 'ws');
      setFormSecurity((nodeToEdit.security as 'tls' | 'reality' | 'none') || 'tls');
      setFormSni(nodeToEdit.sni || '');
      setFormPath(nodeToEdit.path || '/');
      setFormPubKey(nodeToEdit.publicKey || '');

      const rawCred = nodeToEdit.password || '';
      const [credLeft, credRight] = rawCred.includes(':')
        ? [rawCred.slice(0, rawCred.indexOf(':')), rawCred.slice(rawCred.indexOf(':') + 1)]
        : ['', rawCred];
      setFormSsMethod(credLeft || 'aes-256-gcm');
      setFormSsPassword(nodeToEdit.protocolKey === 'trojan' ? rawCred : credRight);
      setFormSshUser(credLeft);
      setFormSshPass(credRight);
      setFormCustomPayload(nodeToEdit.customPayload || DEFAULT_CUSTOM_PAYLOAD);
      setFormDnsServer(nodeToEdit.dnsServer || '1.1.1.1:53');
      setFormNameserver(nodeToEdit.nameserver || '');
    } else {
      setEditingNodeId(null);
      setCustomTab(mode);
      setUriInput('');
      setFormProtocol('vless');
      setFormName('');
      setFormCountry('sg');
      setFormHost('');
      setFormPort('443');
      setFormUuid('');
      setFormTransport('ws');
      setFormSecurity('tls');
      setFormSni('');
      setFormPath('/');
      setFormPubKey('');
      setFormSsMethod('2022-blake3-aes-256-gcm');
      setFormSsPassword('');
      setFormSshUser('');
      setFormSshPass('');
      setFormCustomPayload(DEFAULT_CUSTOM_PAYLOAD);
      setFormDnsServer('1.1.1.1:53');
      setFormNameserver('');
    }
    setActiveModal('custom');
  };

  const saveCustomNode = (node: ServerNode) => {
    const normalized: ServerNode = { ...node, isCustom: true, isProtected: false };
    const idx = customServers.findIndex((s) => s.id === normalized.id);
    const nextCustom =
      idx >= 0
        ? customServers.map((s) => (s.id === normalized.id ? normalized : s))
        : [normalized, ...customServers];

    setCustomServers(nextCustom);
    persistCustomServers(nextCustom);
    selectAndPersistNode(normalized);
    setActiveModal(null);
    setEditingNodeId(null);
    appendLog('OK', `Saved custom ${normalized.protocol} node: ${normalized.name}`);
  };

  const handleDeleteCustomNode = (node: ServerNode) => {
    const nextCustom = customServers.filter((s) => s.id !== node.id);
    setCustomServers(nextCustom);
    persistCustomServers(nextCustom);
    appendLog('WARN', `Deleted custom server: ${node.name}`);

    if (selectedServer.id === node.id) {
      if (connectionState !== 'DISCONNECTED') {
        clearPendingTimers();
        setConnectionState('DISCONNECTED');
        setSpeedDown(0);
        setSpeedUp(0);
      }
      const nextMerged = [...nextCustom, ...remoteServers];
      if (nextMerged.length > 0) {
        selectAndPersistNode(nextMerged[0]);
      }
    }
  };

  const handleCustomSubmit = () => {
    if (customTab === 'uri') {
      const parsed = parseShareUri(uriInput);
      if (!parsed.ok) {
        setFormError(parsed.error);
        return;
      }
      saveCustomNode(parsed.node);
      return;
    }

    const cleanHost = formHost.trim() || formNameserver.trim();
    const portNum = Number(formPort) || 443;
    if (!cleanHost) {
      setFormError('Please enter a Host or Nameserver.');
      return;
    }
    if (formProtocol === 'slowdns' && (!formNameserver.trim() || !formPubKey.trim())) {
      setFormError('SlowDNS requires Nameserver (NS) and Public Key.');
      return;
    }

    const cleanCountry = (formCountry.trim() || 'sg').toLowerCase().slice(0, 2);
    const meta = PROTOCOL_META[formProtocol as JsonProtocolKey];
    const password =
      formProtocol === 'shadowsocks'
        ? `${formSsMethod}:${formSsPassword.trim()}`
        : formProtocol === 'trojan'
          ? formSsPassword.trim()
          : formProtocol === 'ssh_ws' || formProtocol === 'slowdns'
            ? `${formSshUser.trim() || 'root'}:${formSshPass.trim()}`
            : undefined;

    const node: ServerNode = {
      id: editingNodeId || `custom-${Date.now()}`,
      name: formName.trim() || `${meta.badgeLabel} ${cleanHost}`,
      countryCode: cleanCountry,
      countryName: cleanCountry.toUpperCase(),
      protocol: meta.protocol,
      protocolKey: formProtocol as JsonProtocolKey,
      badgeLabel: meta.badgeLabel,
      port: portNum,
      host: cleanHost,
      uuid:
        formProtocol === 'vless' || formProtocol === 'vmess'
          ? formUuid.trim() || undefined
          : undefined,
      password,
      sni: formSni.trim() || undefined,
      path: formPath.trim() || undefined,
      publicKey: formPubKey.trim() || undefined,
      dnsServer: formProtocol === 'slowdns' ? formDnsServer.trim() || '1.1.1.1:53' : undefined,
      nameserver: formProtocol === 'slowdns' ? formNameserver.trim() || undefined : undefined,
      customPayload:
        formProtocol === 'ssh_ws' ? formCustomPayload.trim() || undefined : undefined,
      transport:
        formProtocol === 'vless' || formProtocol === 'vmess' ? formTransport : undefined,
      security:
        formProtocol === 'vless' || formProtocol === 'vmess' ? formSecurity : undefined,
      subtitle: `Custom ${meta.protocol} • :${portNum}`,
      info: `Custom ${meta.protocol} • :${portNum}`,
      pingMs: 42,
      isProtected: false,
      isCustom: true,
    };
    saveCustomNode(node);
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
      clearPendingTimers();
      setConnectionState('CONNECTING');
      setTotalDown(0);
      setTotalUp(0);
      appendLog(
        'CORE',
        `Initializing ${selectedServer.protocol} engine -> ${selectedServer.host}:${selectedServer.port}`
      );

      const t1 = window.setTimeout(() => {
        if (selectedServer.protocolKey === 'ssh_ws') {
          appendLog(
            'CORE',
            selectedServer.customPayload
              ? `VpnService.protect(socket) -> Custom Payload (SNI: ${selectedServer.sni || selectedServer.host})`
              : `VpnService.protect(socket) -> GET ${selectedServer.path || '/'} HTTP/1.1 (Host: ${selectedServer.sni || selectedServer.host}, Upgrade: websocket)`
          );
          appendLog('INFO', 'JSch authenticated -> SOCKS5 dynamic tunnel on 127.0.0.1:10808');
        } else if (selectedServer.protocolKey === 'slowdns') {
          const dns = (selectedServer.dnsServer || '1.1.1.1').split(':')[0];
          appendLog(
            'CORE',
            `SlowDnsTunnel: VpnService.protect(udpSocket) :5353 -> ${dns}:53`
          );
          appendLog(
            'CORE',
            `libdnstt.so (${selectedServer.nameserver || 'ns1.paov2ray.net'}) -> 127.0.0.1:7000 -> JSch SOCKS5 :10808`
          );
        } else {
          appendLog(
            'INFO',
            `ConfigGenerator built ${selectedServer.protocol} JSON (SOCKS5 127.0.0.1:10808, SNI: ${selectedServer.sni || 'direct'})`
          );
          appendLog('CORE', 'AndroidLibXrayLite (libv2ray.aar) startLoop(config, 0) running');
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
          `Connected to ${selectedServer.name} (${selectedServer.pingMs} ms) • TrafficStats active`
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
                    openCustomServerModal('manual');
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
                    openCustomServerModal('uri');
                  }}
                  className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                >
                  <Upload className="w-4 h-4 text-[#00B8D4]" />
                  <span>Import URI Config</span>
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
            {selectedServer.badgeLabel} :{selectedServer.port}
          </div>
        </div>

        {/* 5. Server Node Selector Card */}
        <button
          type="button"
          onClick={() => setActiveModal('servers')}
          className="mt-3 w-full rounded-2xl bg-[#131B24] border border-[#1F2B38] hover:border-[#00E676]/40 px-3.5 py-3 flex items-center gap-3 text-left transition-colors shrink-0"
        >
          <CountryFlag
            countryCode={selectedServer.countryCode}
            countryName={selectedServer.countryName}
            sizeClass="w-11 h-11"
          />

          <div className="flex-1 min-w-0">
            <div className="text-[10px] font-bold tracking-wider text-[#00B8D4]">
              SERVER NODE
            </div>
            <div className="flex items-center gap-1.5 mt-0.5">
              <span className="text-[15px] font-bold text-slate-50 truncate">
                {selectedServer.name}
              </span>
              {selectedServer.isProtected && (
                <Lock className="w-3.5 h-3.5 text-[#2979FF] shrink-0" />
              )}
              {selectedServer.isCustom && (
                <span className="text-[10px] font-bold text-[#00E676] shrink-0">
                  · Custom
                </span>
              )}
            </div>
            <div className="text-xs text-slate-400 truncate mt-0.5">
              {selectedServer.subtitle}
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
                  onClick={() => openCustomServerModal('manual')}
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
              {filteredServers.map((node) => {
                const isCurrent = node.id === selectedServer.id;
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
                              aria-label="Edit Custom Server"
                              onClick={(e) => {
                                e.stopPropagation();
                                openCustomServerModal('manual', node);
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
                          <span
                            className={`text-[11px] font-mono tabular-nums ${
                              node.pingMs < 80 ? 'text-[#00E676]' : 'text-[#FFD60A]'
                            }`}
                          >
                            {node.pingMs} ms
                          </span>
                        )}
                        {isCurrent && (
                          <CheckCircle2 className="w-3.5 h-3.5 text-[#00E676]" />
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* Overflow & Tab Modals */}
      {activeModal && activeModal !== 'servers' && (
        <div className="absolute inset-0 z-40 bg-black/75 backdrop-blur-[2px] flex items-center justify-center p-4">
          <div className="w-full rounded-2xl bg-[#131B24] border border-[#1F2B38] p-4 shadow-2xl max-h-[88%] flex flex-col">
            {(activeModal === 'update' || activeModal === 'update_url') && (
              <>
                <h3 className="text-sm font-bold text-slate-50">
                  {activeModal === 'update_url' ? 'Server Update URL' : 'Online Server Update'}
                </h3>
                <p className="text-xs text-slate-400 mt-1 leading-relaxed">
                  Paste or edit your GitHub Raw <span className="font-mono text-slate-200">servers.json</span> URL. Custom added servers stay preserved on update.
                </p>

                <label className="block mt-3 text-[10px] font-semibold text-slate-400">
                  GitHub Raw JSON URL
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
                        Downloading &amp; parsing servers.json...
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

            {activeModal === 'custom' && (
              <>
                <div className="flex items-center justify-between gap-2 shrink-0">
                  <h3 className="text-sm font-bold text-slate-50">
                    {editingNodeId ? 'Edit Custom Server' : 'Add / Import Custom Server'}
                  </h3>
                  <button
                    type="button"
                    aria-label="Close Custom Server Dialog"
                    onClick={() => setActiveModal(null)}
                    className="text-slate-400 hover:text-slate-100"
                  >
                    <X className="w-4 h-4" />
                  </button>
                </div>

                {!editingNodeId && (
                  <div className="mt-2.5 grid grid-cols-2 gap-1.5 p-1 rounded-xl bg-[#0B1015] border border-[#1F2B38] shrink-0">
                    <button
                      type="button"
                      onClick={() => {
                        setCustomTab('uri');
                        setFormError(null);
                      }}
                      className={`py-1.5 rounded-lg text-xs font-bold transition-colors ${
                        customTab === 'uri'
                          ? 'bg-[#00E676] text-[#0B1015]'
                          : 'text-slate-400 hover:text-slate-200'
                      }`}
                    >
                      Clipboard URI
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setCustomTab('manual');
                        setFormError(null);
                      }}
                      className={`py-1.5 rounded-lg text-xs font-bold transition-colors ${
                        customTab === 'manual'
                          ? 'bg-[#00E676] text-[#0B1015]'
                          : 'text-slate-400 hover:text-slate-200'
                      }`}
                    >
                      Manual Form
                    </button>
                  </div>
                )}

                <div className="mt-3 flex-1 overflow-y-auto dark-scroll pr-1 space-y-2.5">
                  {customTab === 'uri' ? (
                    <>
                      <p className="text-[11px] text-slate-400 leading-relaxed">
                        Paste a <span className="font-mono text-slate-200">vless://</span>,{' '}
                        <span className="font-mono text-slate-200">vmess://</span>,{' '}
                        <span className="font-mono text-slate-200">ss://</span>, or{' '}
                        <span className="font-mono text-slate-200">trojan://</span> link.
                      </p>
                      <textarea
                        rows={4}
                        value={uriInput}
                        onChange={(e) => {
                          setUriInput(e.target.value);
                          setFormError(null);
                        }}
                        placeholder="vless://uuid@host:443?type=ws&security=tls&sni=cdn.example.com#MyNode"
                        className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none p-2.5 text-[11px] font-mono text-slate-100 placeholder:text-slate-600"
                      />
                      <button
                        type="button"
                        onClick={() => handlePasteClipboard('uri')}
                        className="w-full py-2 rounded-xl border border-[#1F2B38] bg-[#0B1015] hover:border-[#00B8D4] text-xs font-semibold text-slate-200 flex items-center justify-center gap-1.5"
                      >
                        <ClipboardPaste className="w-3.5 h-3.5 text-[#00B8D4]" />
                        <span>Paste from Clipboard</span>
                      </button>
                    </>
                  ) : (
                    <>
                      <div className="flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1">
                        {(
                          [
                            ['vless', 'VLESS'],
                            ['vmess', 'VMess'],
                            ['shadowsocks', 'SS'],
                            ['ssh_ws', 'SSH-WS'],
                            ['slowdns', 'SlowDNS'],
                          ] as Array<[ManualProtocolKey, string]>
                        ).map(([key, label]) => (
                          <button
                            key={key}
                            type="button"
                            onClick={() => {
                              setFormProtocol(key);
                              setFormError(null);
                              if (!editingNodeId) {
                                setFormPort(
                                  key === 'shadowsocks'
                                    ? '8388'
                                    : key === 'ssh_ws'
                                      ? '80'
                                      : key === 'slowdns'
                                        ? '5300'
                                        : '443'
                                );
                              }
                            }}
                            className={`px-2.5 py-1 rounded-full text-[10px] font-bold whitespace-nowrap ${
                              formProtocol === key
                                ? 'bg-[#00E676] text-[#0B1015]'
                                : 'bg-[#0B1015] text-slate-400 border border-[#1F2B38]'
                            }`}
                          >
                            {label}
                          </button>
                        ))}
                      </div>

                      <input
                        type="text"
                        value={formName}
                        onChange={(e) => setFormName(e.target.value)}
                        placeholder="Server Name (e.g. SG Custom VIP)"
                        className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs text-slate-100 placeholder:text-slate-600"
                      />

                      <div className="grid grid-cols-3 gap-2">
                        <input
                          type="text"
                          value={formHost}
                          onChange={(e) => setFormHost(e.target.value)}
                          placeholder={formProtocol === 'slowdns' ? 'SSH Host (opt)' : 'Host / IP'}
                          className="col-span-2 rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <input
                          type="text"
                          value={formPort}
                          onChange={(e) => setFormPort(e.target.value.replace(/\D/g, ''))}
                          placeholder="Port"
                          className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                      </div>

                      <input
                        type="text"
                        value={formCountry}
                        onChange={(e) => setFormCountry(e.target.value.slice(0, 2).toLowerCase())}
                        placeholder="Country Code (sg, th, jp, us, id)"
                        className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />

                      {(formProtocol === 'vless' || formProtocol === 'vmess') && (
                        <>
                          <input
                            type="text"
                            value={formUuid}
                            onChange={(e) => setFormUuid(e.target.value)}
                            placeholder="UUID"
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <div className="flex items-center gap-1.5">
                            {(['ws', 'tcp', 'grpc'] as const).map((net) => (
                              <button
                                key={net}
                                type="button"
                                onClick={() => setFormTransport(net)}
                                className={`px-2.5 py-1 rounded-full text-[10px] font-bold ${
                                  formTransport === net
                                    ? 'bg-[#00B8D4] text-[#0B1015]'
                                    : 'bg-[#0B1015] text-slate-400 border border-[#1F2B38]'
                                }`}
                              >
                                {net.toUpperCase()}
                              </button>
                            ))}
                            {(['tls', 'reality', 'none'] as const)
                              .filter((s) => !(formProtocol === 'vmess' && s === 'reality'))
                              .map((sec) => (
                                <button
                                  key={sec}
                                  type="button"
                                  onClick={() => setFormSecurity(sec)}
                                  className={`px-2.5 py-1 rounded-full text-[10px] font-bold ${
                                    formSecurity === sec
                                      ? 'bg-[#00E676] text-[#0B1015]'
                                      : 'bg-[#0B1015] text-slate-400 border border-[#1F2B38]'
                                  }`}
                                >
                                  {sec.toUpperCase()}
                                </button>
                              ))}
                          </div>
                          <div className="grid grid-cols-2 gap-2">
                            <input
                              type="text"
                              value={formSni}
                              onChange={(e) => setFormSni(e.target.value)}
                              placeholder="SNI / Host"
                              className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                            <input
                              type="text"
                              value={formPath}
                              onChange={(e) => setFormPath(e.target.value)}
                              placeholder="WS Path (/ws)"
                              className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                          </div>
                          {formSecurity === 'reality' && (
                            <input
                              type="text"
                              value={formPubKey}
                              onChange={(e) => setFormPubKey(e.target.value)}
                              placeholder="Reality Public Key (pbk)"
                              className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                          )}
                        </>
                      )}

                      {formProtocol === 'shadowsocks' && (
                        <>
                          <select
                            value={formSsMethod}
                            onChange={(e) => setFormSsMethod(e.target.value)}
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100"
                          >
                            <option value="2022-blake3-aes-256-gcm">2022-blake3-aes-256-gcm</option>
                            <option value="aes-256-gcm">aes-256-gcm</option>
                            <option value="aes-128-gcm">aes-128-gcm</option>
                            <option value="chacha20-ietf-poly1305">chacha20-ietf-poly1305</option>
                          </select>
                          <input
                            type="text"
                            value={formSsPassword}
                            onChange={(e) => setFormSsPassword(e.target.value)}
                            placeholder="Shadowsocks Password"
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                        </>
                      )}

                      {formProtocol === 'trojan' && (
                        <>
                          <input
                            type="text"
                            value={formSsPassword}
                            onChange={(e) => setFormSsPassword(e.target.value)}
                            placeholder="Trojan Password"
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <input
                            type="text"
                            value={formSni}
                            onChange={(e) => setFormSni(e.target.value)}
                            placeholder="SNI / Host"
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                        </>
                      )}

                      {formProtocol === 'ssh_ws' && (
                        <>
                          <div className="grid grid-cols-2 gap-2">
                            <input
                              type="text"
                              value={formSshUser}
                              onChange={(e) => setFormSshUser(e.target.value)}
                              placeholder="SSH Username"
                              className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                            <input
                              type="text"
                              value={formSshPass}
                              onChange={(e) => setFormSshPass(e.target.value)}
                              placeholder="SSH Password"
                              className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                          </div>
                          <div className="grid grid-cols-2 gap-2">
                            <input
                              type="text"
                              value={formSni}
                              onChange={(e) => setFormSni(e.target.value)}
                              placeholder="SNI / Bug Host"
                              className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                            <input
                              type="text"
                              value={formPath}
                              onChange={(e) => setFormPath(e.target.value)}
                              placeholder="WS Path (/ssh-ws)"
                              className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                          </div>
                          <label className="block text-[10px] font-semibold text-slate-400">
                            Custom Payload ([host], [sni], [path], [crlf])
                          </label>
                          <textarea
                            rows={3}
                            value={formCustomPayload}
                            onChange={(e) => setFormCustomPayload(e.target.value)}
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none p-2.5 text-[10px] font-mono text-slate-100"
                          />
                        </>
                      )}

                      {formProtocol === 'slowdns' && (
                        <>
                          <input
                            type="text"
                            value={formNameserver}
                            onChange={(e) => setFormNameserver(e.target.value)}
                            placeholder="Nameserver (e.g. ns1.example.com)"
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <input
                            type="text"
                            value={formPubKey}
                            onChange={(e) => setFormPubKey(e.target.value)}
                            placeholder="SlowDNS Public Key (Hex)"
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <input
                            type="text"
                            value={formDnsServer}
                            onChange={(e) => setFormDnsServer(e.target.value)}
                            placeholder="DNS Resolver (1.1.1.1:53)"
                            className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <div className="grid grid-cols-2 gap-2">
                            <input
                              type="text"
                              value={formSshUser}
                              onChange={(e) => setFormSshUser(e.target.value)}
                              placeholder="SSH Username"
                              className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                            <input
                              type="text"
                              value={formSshPass}
                              onChange={(e) => setFormSshPass(e.target.value)}
                              placeholder="SSH Password"
                              className="rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                            />
                          </div>
                        </>
                      )}
                    </>
                  )}

                  {formError && (
                    <div className="text-[11px] font-semibold text-[#FF3B30]">{formError}</div>
                  )}
                </div>

                <div className="mt-4 flex justify-end gap-2 shrink-0">
                  <button
                    type="button"
                    onClick={() => setActiveModal(null)}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400 hover:text-slate-200"
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={handleCustomSubmit}
                    className="px-4 py-1.5 rounded-lg text-xs font-bold bg-[#00E676] text-[#0B1015]"
                  >
                    {customTab === 'uri'
                      ? 'Import & Save'
                      : editingNodeId
                        ? 'Update Server'
                        : 'Save Server'}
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
