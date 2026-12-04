import { useEffect, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  ClipboardPaste,
  Copy,
  Download,
  Eye,
  EyeOff,
  Fingerprint,
  FolderOpen,
  Globe,
  LayoutGrid,
  Link2,
  Loader2,
  Lock,
  LockOpen,
  Megaphone,
  Menu,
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
  Terminal,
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
  ServerNode,
  VpnProtocol,
  exportLockedConfig,
  exportVipConfig,
  extractPortFromDnsResolver,
  formatBytes,
  getOrCreateWebDeviceId,
  importConfigText,
  importVipConfig,
  isDateExpired,
  isSupportedProtocol,
  normalizeSlowDnsMode,
  parseSubscriptionPayload,
  verifyAdminPassword,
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
  | 'update'
  | 'admin_unlock'
  | 'import_vip'
  | 'export_vip'
  | 'dev_logs';

type CustomSheetTab = 'link_file' | 'manual';

const STORAGE_KEY_BUNDLE = 'pao_v2ray_sub_bundle_v5';
const STORAGE_KEY_CUSTOM = 'pao_v2ray_custom_servers_v3';
const STORAGE_KEY_URL = 'pao_v2ray_update_url_v3';
const STORAGE_KEY_SELECTED = 'pao_v2ray_selected_id_v1';

const QUICK_PORTS = ['80', '443', '2052', '2086', '8080', '8443', '8880'];
const SSH_QUICK_PORTS = ['22', '80', '443', '8080', '8880', '2052', '2086'];
const PAYLOAD_TAGS = ['[crlf]', '[split]', '[host]', '[port]', '[ua]'];
const DEFAULT_SSH_PAYLOAD =
  'GET / HTTP/1.1[crlf]Host: [host][crlf]Upgrade: websocket[crlf]Connection: Upgrade[crlf][crlf]';
const SS_CIPHERS = [
  'aes-256-gcm',
  'chacha20-ietf-poly1305',
  'aes-128-gcm',
  '2022-blake3-aes-256-gcm',
  '2022-blake3-aes-128-gcm',
];
const TRANSPORTS = ['ws', 'tcp', 'grpc', 'httpupgrade'];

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
        return parsed
          .filter((s) => s && isSupportedProtocol(s.protocol))
          .map((s) => ({ ...s, isCustom: true, isProtected: Boolean(s.isProtected) }));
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
      if (parsed && Array.isArray(parsed.servers)) {
        const filtered = parsed.servers.filter((s) => s && isSupportedProtocol(s.protocol));
        if (filtered.length > 0) {
          return { ...parsed, servers: filtered };
        }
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
      message: `Xray, SSH WS & SlowDNS ready • ${initialCustom.length} custom + ${initialRemote.servers.length} cached nodes`,
    },
  ]);
  const [logExpanded, setLogExpanded] = useState(false);

  const [menuOpen, setMenuOpen] = useState(false);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [isAdminMode, setIsAdminMode] = useState(false);
  const [deviceId] = useState<string>(() => getOrCreateWebDeviceId());
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [activeModal, setActiveModal] = useState<ActiveModal>(null);
  const [protocolFilter, setProtocolFilter] = useState<'All' | VpnProtocol>('All');
  const [activeTab, setActiveTab] = useState<BottomTab>('app');

  // Hidden Admin Mode unlock & VIP Config modal state
  const [adminTapCount, setAdminTapCount] = useState(0);
  const [lastAdminTapMs, setLastAdminTapMs] = useState(0);
  const [adminPasswordInput, setAdminPasswordInput] = useState('');
  const [showAdminPassword, setShowAdminPassword] = useState(false);
  const [adminUnlockError, setAdminUnlockError] = useState<string | null>(null);

  const [vipImportInput, setVipImportInput] = useState('');
  const [vipImportError, setVipImportError] = useState<string | null>(null);

  const [vipExportAll, setVipExportAll] = useState(false);
  const [vipTargetDeviceId, setVipTargetDeviceId] = useState('');
  const [vipExpiresAt, setVipExpiresAt] = useState('');
  const [vipAdminNote, setVipAdminNote] = useState('');
  const [vipExportStatus, setVipExportStatus] = useState<string | null>(null);
  const [vipExportError, setVipExportError] = useState<string | null>(null);

  // Add / Import / Edit Server 2-tab Bottom Sheet state
  const [customTab, setCustomTab] = useState<CustomSheetTab>('link_file');
  const [editingNode, setEditingNode] = useState<ServerNode | null>(null);
  const [uriInput, setUriInput] = useState('');
  const [formError, setFormError] = useState<string | null>(null);
  const [statusNotice, setStatusNotice] = useState<string | null>(null);

  // Tab 2: Manual Config (VLESS / VMess / Shadowsocks / SSH WS)
  const [manualProtocol, setManualProtocol] = useState<VpnProtocol>('VLESS');
  const [manualName, setManualName] = useState('');
  const [manualHost, setManualHost] = useState('');
  const [manualPort, setManualPort] = useState('443');
  const [manualUuid, setManualUuid] = useState('');
  const [manualCipher, setManualCipher] = useState('aes-256-gcm');
  const [manualSsPass, setManualSsPass] = useState('');
  const [showSsPass, setShowSsPass] = useState(false);
  const [manualTransport, setManualTransport] = useState('ws');
  const [manualSecurity, setManualSecurity] = useState('none');
  const [manualSni, setManualSni] = useState('');
  const [manualPath, setManualPath] = useState('/');
  const [manualPubKey, setManualPubKey] = useState('');
  const [manualShortId, setManualShortId] = useState('');
  const [manualAlterId, setManualAlterId] = useState('0');
  const [manualVmessSec, setManualVmessSec] = useState('auto');

  // SSH WS + HTTP Proxy + Custom Payload state
  const [manualSshUser, setManualSshUser] = useState('');
  const [manualSshPass, setManualSshPass] = useState('');
  const [showSshPass, setShowSshPass] = useState(false);
  const [manualProxyHost, setManualProxyHost] = useState('');
  const [manualProxyPort, setManualProxyPort] = useState('');
  const [manualSshUseTls, setManualSshUseTls] = useState(false);
  const [manualPayload, setManualPayload] = useState(DEFAULT_SSH_PAYLOAD);

  // SlowDNS (DNSTT) state
  const [manualDnsResolver, setManualDnsResolver] = useState('1.1.1.1:53');
  const [manualDnsMode, setManualDnsMode] = useState<'udp' | 'doh' | 'dot'>('udp');
  const [manualNameserver, setManualNameserver] = useState('');

  // Split Tunneling & Settings toggles
  const [splitBanking, setSplitBanking] = useState(true);
  const [splitLan, setSplitLan] = useState(true);
  const [proxyBrowsers, setProxyBrowsers] = useState(true);
  const [bypassLan, setBypassLan] = useState(true);
  const [muxEnabled, setMuxEnabled] = useState(false);
  const [wakeLock, setWakeLock] = useState(true);

  const timersRef = useRef<number[]>([]);
  const toastTimerRef = useRef<number | null>(null);
  const logContainerRef = useRef<HTMLDivElement>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const vipFileInputRef = useRef<HTMLInputElement>(null);
  const payloadTextareaRef = useRef<HTMLTextAreaElement>(null);

  const showToast = (msg: string) => {
    setToastMessage(msg);
    if (toastTimerRef.current) {
      window.clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = window.setTimeout(() => {
      setToastMessage(null);
    }, 2600);
  };

  const handleCopyDeviceId = async () => {
    try {
      await navigator.clipboard.writeText(deviceId);
    } catch {
      // Fallback still displays toast
    }
    showToast(`Device ID copied: ${deviceId}`);
  };

  const handleSecretAdminTap = () => {
    const now = Date.now();
    const next = now - lastAdminTapMs <= 1600 ? adminTapCount + 1 : 1;
    setLastAdminTapMs(now);
    if (next >= 5) {
      setAdminTapCount(0);
      if (isAdminMode) {
        showToast('Admin Mode is already unlocked');
      } else {
        setDrawerOpen(false);
        setAdminPasswordInput('');
        setAdminUnlockError(null);
        setShowAdminPassword(false);
        setActiveModal('admin_unlock');
      }
    } else {
      setAdminTapCount(next);
    }
  };

  const handleUnlockAdminSubmit = async () => {
    const ok = await verifyAdminPassword(adminPasswordInput);
    if (ok) {
      setIsAdminMode(true);
      setActiveModal(null);
      setAdminPasswordInput('');
      setAdminUnlockError(null);
      showToast('Admin Mode unlocked');
      appendLog('OK', 'Admin Mode unlocked');
    } else {
      setAdminUnlockError('Incorrect administrator password');
    }
  };

  const handleVipFileSelected = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    try {
      const text = await file.text();
      setVipImportInput(text.trim());
      setVipImportError(null);
    } catch {
      setVipImportError('Failed to read .pao / .vip file');
    }
  };

  const handleImportVipSubmit = async () => {
    const res = await importVipConfig(vipImportInput, deviceId);
    if (!res.ok) {
      setVipImportError(res.error);
      return;
    }
    saveCustomNodes(res.result.servers);
    setVipImportInput('');
    setVipImportError(null);
    showToast(`Imported ${res.result.servers.length} VIP server(s)`);
    appendLog('OK', `Imported ${res.result.servers.length} encrypted VIP config(s)`);
  };

  const computeFutureDate = (days: number): string => {
    const d = new Date(Date.now() + days * 86400000);
    return d.toISOString().slice(0, 10);
  };

  const buildVipExportPayload = async (): Promise<string | null> => {
    const targets = vipExportAll
      ? servers
      : selectedServer
        ? [selectedServer]
        : servers[0]
          ? [servers[0]]
          : [];
    if (!targets.length) {
      setVipExportError('No servers available to export');
      return null;
    }
    try {
      return await exportVipConfig(
        targets,
        vipTargetDeviceId.trim() || undefined,
        vipExpiresAt.trim() || undefined,
        vipAdminNote.trim() || undefined
      );
    } catch (err) {
      setVipExportError(err instanceof Error ? err.message : 'Failed to encrypt VIP config');
      return null;
    }
  };

  const handleDownloadVipFile = async (ext: 'pao' | 'vip') => {
    const encrypted = await buildVipExportPayload();
    if (!encrypted) return;
    const blob = new Blob([encrypted], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `pao_vip_config.${ext}`;
    a.click();
    URL.revokeObjectURL(url);
    setVipExportError(null);
    setVipExportStatus(`Exported AES-256-GCM pao_vip_config.${ext}`);
    showToast(`Saved pao_vip_config.${ext}`);
  };

  const handleCopyVipPayload = async () => {
    const encrypted = await buildVipExportPayload();
    if (!encrypted) return;
    try {
      await navigator.clipboard.writeText(encrypted);
      setVipExportError(null);
      setVipExportStatus('Copied AES-256-GCM VIP Config to clipboard');
      showToast('Copied encrypted VIP Config');
    } catch {
      setVipExportError('Clipboard write blocked by browser — download .pao or .vip instead');
    }
  };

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
    setShowSsPass(false);
    setShowSshPass(false);

    if (nodeToEdit) {
      setEditingNode(nodeToEdit);
      setCustomTab('manual');
      setManualProtocol(nodeToEdit.protocol);
      setManualName(nodeToEdit.name);
      setManualHost(nodeToEdit.host);
      setManualPort(String(nodeToEdit.port));
      setManualUuid(nodeToEdit.uuid || '');
      const rawPass = nodeToEdit.password || '';
      const inferredCipher =
        nodeToEdit.cipher || (rawPass.includes(':') ? rawPass.split(':')[0].trim() : 'aes-256-gcm');
      const inferredSecret =
        nodeToEdit.cipher && rawPass.startsWith(`${nodeToEdit.cipher}:`)
          ? rawPass.slice(nodeToEdit.cipher.length + 1)
          : rawPass.includes(':')
            ? rawPass.slice(rawPass.indexOf(':') + 1)
            : rawPass;
      setManualCipher(inferredCipher || 'aes-256-gcm');
      setManualSsPass(inferredSecret);
      setManualTransport(nodeToEdit.transport || 'ws');
      setManualSecurity(nodeToEdit.security || 'none');
      setManualSni(nodeToEdit.sni || nodeToEdit.wsHost || '');
      setManualPath(nodeToEdit.path || '/');
      setManualPubKey(nodeToEdit.publicKey || '');
      setManualShortId(nodeToEdit.shortId || '');
      setManualAlterId(String(nodeToEdit.alterId ?? 0));
      setManualVmessSec(nodeToEdit.vmessSecurity || 'auto');
      setManualSshUser(nodeToEdit.username || '');
      setManualSshPass(
        nodeToEdit.protocol === 'SSH WS' || nodeToEdit.protocol === 'SlowDNS' ? rawPass : ''
      );
      setManualProxyHost(nodeToEdit.proxyHost || '');
      setManualProxyPort(nodeToEdit.proxyPort ? String(nodeToEdit.proxyPort) : '');
      setManualSshUseTls(nodeToEdit.protocol === 'SSH WS' && nodeToEdit.security === 'tls');
      setManualPayload(nodeToEdit.payload ?? '');
      setManualDnsResolver(nodeToEdit.dnsResolver || '1.1.1.1:53');
      setManualDnsMode(
        normalizeSlowDnsMode(nodeToEdit.dnsMode, nodeToEdit.dnsResolver || '1.1.1.1:53')
      );
      setManualNameserver(
        nodeToEdit.nameserver || (nodeToEdit.protocol === 'SlowDNS' ? nodeToEdit.host : '')
      );
    } else {
      setEditingNode(null);
      setCustomTab(tab);
      setUriInput('');
      setManualProtocol('VLESS');
      setManualName('');
      setManualHost('');
      setManualPort('443');
      setManualUuid('');
      setManualCipher('aes-256-gcm');
      setManualSsPass('');
      setManualTransport('ws');
      setManualSecurity('none');
      setManualSni('');
      setManualPath('/');
      setManualPubKey('');
      setManualShortId('');
      setManualAlterId('0');
      setManualVmessSec('auto');
      setManualSshUser('');
      setManualSshPass('');
      setManualProxyHost('');
      setManualProxyPort('');
      setManualSshUseTls(false);
      setManualPayload(DEFAULT_SSH_PAYLOAD);
      setManualDnsResolver('1.1.1.1:53');
      setManualDnsMode('udp');
      setManualNameserver('');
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
    const cleanName =
      node.name
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, '_')
        .replace(/^_|_$/g, '') || 'pao_config';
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
        appendLog('WARN', 'No server selected. Import a VIP Config or tap Update first.');
        setActiveModal('servers');
        return;
      }
      if (selectedServer.expiresAt && isDateExpired(selectedServer.expiresAt)) {
        appendLog('WARN', `VIP Config expired on ${selectedServer.expiresAt}`);
        showToast(`VIP Config expired on ${selectedServer.expiresAt}`);
        return;
      }
      clearPendingTimers();
      setConnectionState('CONNECTING');
      setTotalDown(0);
      setTotalUp(0);
      const activeNode = selectedServer;

      if (activeNode.protocol === 'SlowDNS') {
        const resolver = activeNode.dnsResolver || '1.1.1.1:53';
        const mode = normalizeSlowDnsMode(activeNode.dnsMode, resolver);
        const flag = mode === 'doh' ? '-doh' : mode === 'dot' ? '-dot' : '-udp';
        const nsDomain = activeNode.nameserver || activeNode.host;
        appendLog(
          'SLOWDNS',
          `[1/3] Starting libdnstt.so (${flag} ${resolver}, ns=${nsDomain} -> 127.0.0.1:7000)`
        );

        const t1 = window.setTimeout(() => {
          appendLog(
            'SLOWDNS',
            activeNode.username
              ? `DNSTT 127.0.0.1:7000 -> JSch SSH (${activeNode.username}) -> SOCKS5 127.0.0.1:10808`
              : 'DNSTT 127.0.0.1:7000 -> Direct SOCKS5 relay listening on 127.0.0.1:10808'
          );
        }, 550);

        const t2 = window.setTimeout(() => {
          appendLog(
            'INFO',
            '[2/3] VpnService.Builder (addDisallowedApplication) -> TProxyService (hev-socks5-tunnel)'
          );
          setConnectionState('CONNECTED');
          appendLog(
            'OK',
            `[3/3] Connected to ${activeNode.name} (SlowDNS ${mode.toUpperCase()} :${activeNode.port}) • hev-socks5-tunnel active`
          );
        }, 1350);

        timersRef.current.push(t1, t2);
      } else if (activeNode.protocol === 'SSH WS') {
        const proxyTarget = activeNode.proxyHost
          ? `${activeNode.proxyHost}:${activeNode.proxyPort ?? activeNode.port}`
          : `${activeNode.host}:${activeNode.port}`;
        appendLog(
          'CORE',
          `[1/3] Starting SSH WS + HTTP Payload -> ${activeNode.host}:${activeNode.port} (proxy ${proxyTarget})`
        );

        const t1 = window.setTimeout(() => {
          appendLog(
            'INFO',
            `PayloadSocketFactory: VpnService.protect(sock) -> HTTP/1.1 101 Switching Protocols (${activeNode.security === 'tls' ? 'TLS/SNI' : 'HTTP/WS'})`
          );
          appendLog(
            'CORE',
            `SshWsTunnelManager: JSch authenticated (${activeNode.username || 'root'}) • SOCKS5 listening on 127.0.0.1:10808`
          );
        }, 550);

        const t2 = window.setTimeout(() => {
          appendLog(
            'INFO',
            '[2/3] VpnService.Builder (10.0.0.2/24, DNS 1.1.1.1/8.8.8.8) -> TProxyService (hev-socks5-tunnel)'
          );
          setConnectionState('CONNECTED');
          appendLog(
            'OK',
            `[3/3] Connected to ${activeNode.name} (SSH WS :${activeNode.port}) • hev-socks5-tunnel active`
          );
        }, 1350);

        timersRef.current.push(t1, t2);
      } else {
        appendLog(
          'CORE',
          `Initializing Xray ${activeNode.protocol} -> ${activeNode.host}:${activeNode.port}`
        );

        const t1 = window.setTimeout(() => {
          appendLog(
            'INFO',
            `Os.setenv(XRAY_VLESS_ALLOW_INSECURE=true) • ConfigGenerator built ${activeNode.protocol} JSON (SOCKS5 127.0.0.1:10808, net=${activeNode.transport || 'tcp'}, sec=${activeNode.security || 'none'})`
          );
          appendLog('CORE', 'AndroidLibXrayLite startLoop(config, 0) listening on 127.0.0.1:10808');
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
      }
    } else {
      clearPendingTimers();
      setConnectionState('DISCONNECTED');
      setSpeedDown(0);
      setSpeedUp(0);
      appendLog('WARN', 'Stopped TProxyService & local SOCKS5 tunnel, closed TUN fd');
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

  const insertPayloadTag = (tag: string) => {
    const el = payloadTextareaRef.current;
    if (!el) {
      setManualPayload((prev) => prev + tag);
      return;
    }
    const start = el.selectionStart ?? manualPayload.length;
    const end = el.selectionEnd ?? manualPayload.length;
    const next = manualPayload.slice(0, start) + tag + manualPayload.slice(end);
    setManualPayload(next);
    window.requestAnimationFrame(() => {
      el.focus();
      el.setSelectionRange(start + tag.length, start + tag.length);
    });
  };

  const handleSaveManualNode = () => {
    if (manualProtocol === 'SlowDNS') {
      const cleanResolver = manualDnsResolver.trim();
      const cleanNs = manualNameserver.trim();
      const cleanPubKey = manualPubKey.trim();
      if (!cleanResolver) {
        setFormError('Please enter Custom DNS IP / Resolver.');
        return;
      }
      if (!cleanNs) {
        setFormError('Please enter Nameserver (NS Domain).');
        return;
      }
      if (!cleanPubKey) {
        setFormError('Please enter DNSTT Public Key.');
        return;
      }
      const mode = normalizeSlowDnsMode(manualDnsMode, cleanResolver);
      const resolvedPort = extractPortFromDnsResolver(cleanResolver, mode);
      const sub = `SlowDNS • ${mode.toUpperCase()} • ${cleanResolver}`;
      const node: ServerNode = {
        id: editingNode?.id || `custom-${Date.now()}`,
        name: manualName.trim() || `SlowDNS ${cleanNs}`,
        countryCode: editingNode?.countryCode || 'sg',
        countryName: editingNode?.countryName || 'SG',
        protocol: 'SlowDNS',
        protocolKey: 'slowdns',
        badgeLabel: 'DNSTT',
        port: resolvedPort,
        host: cleanNs,
        username: manualSshUser.trim() || undefined,
        password: manualSshPass || undefined,
        dnsResolver: cleanResolver,
        dnsMode: mode,
        nameserver: cleanNs,
        publicKey: cleanPubKey,
        subtitle: sub,
        info: sub,
        pingMs: editingNode?.pingMs ?? 0,
        isProtected: editingNode?.isProtected ?? false,
        isCustom: true,
      };
      saveCustomNodes([node]);
      return;
    }

    const cleanHost = manualHost.trim();
    const port = Number(manualPort);
    if (!cleanHost) {
      setFormError('Please enter Host / IP.');
      return;
    }
    if (!Number.isInteger(port) || port < 1 || port > 65535) {
      setFormError('Port must be between 1 and 65535.');
      return;
    }

    if (manualProtocol === 'SSH WS') {
      const cleanUser = manualSshUser.trim();
      if (!cleanUser) {
        setFormError('Please enter SSH Username.');
        return;
      }
      const cleanProxyHost = manualProxyHost.trim() || undefined;
      let parsedProxyPort: number | undefined;
      if (manualProxyPort.trim()) {
        const p = Number(manualProxyPort.trim());
        if (!Number.isInteger(p) || p < 1 || p > 65535) {
          setFormError('HTTP Proxy Port must be between 1 and 65535.');
          return;
        }
        parsedProxyPort = p;
      }
      const cleanSni = manualSni.trim() || undefined;
      const cleanPayload = manualPayload || undefined;
      const sub = cleanProxyHost
        ? `SSH WS • :${port} via ${cleanProxyHost}:${parsedProxyPort ?? port}`
        : `SSH WS • :${port}`;

      const node: ServerNode = {
        id: editingNode?.id || `custom-${Date.now()}`,
        name: manualName.trim() || `SSH WS ${cleanHost}:${port}`,
        countryCode: editingNode?.countryCode || 'sg',
        countryName: editingNode?.countryName || 'SG',
        protocol: 'SSH WS',
        protocolKey: 'ssh',
        badgeLabel: 'SSH',
        port,
        host: cleanHost,
        username: cleanUser,
        password: manualSshPass,
        proxyHost: cleanProxyHost,
        proxyPort: parsedProxyPort,
        payload: cleanPayload,
        sni: cleanSni,
        transport: manualSshUseTls ? 'ssl' : 'ws',
        security: manualSshUseTls ? 'tls' : 'none',
        subtitle: sub,
        info: sub,
        pingMs: editingNode?.pingMs ?? 0,
        isProtected: editingNode?.isProtected ?? false,
        isCustom: true,
      };
      saveCustomNodes([node]);
      return;
    }

    if (manualProtocol === 'Shadowsocks') {
      if (!manualSsPass.trim()) {
        setFormError('Please enter Shadowsocks password / key.');
        return;
      }
      const cipherVal = manualCipher.trim() || 'aes-256-gcm';
      const node: ServerNode = {
        id: editingNode?.id || `custom-${Date.now()}`,
        name: manualName.trim() || `SS ${cleanHost}:${port}`,
        countryCode: editingNode?.countryCode || 'sg',
        countryName: editingNode?.countryName || 'SG',
        protocol: 'Shadowsocks',
        protocolKey: 'shadowsocks',
        badgeLabel: 'SS',
        port,
        host: cleanHost,
        password: `${cipherVal}:${manualSsPass.trim()}`,
        cipher: cipherVal,
        subtitle: `Shadowsocks • ${cipherVal} • :${port}`,
        info: `Shadowsocks • ${cipherVal} • :${port}`,
        pingMs: editingNode?.pingMs ?? 0,
        isProtected: editingNode?.isProtected ?? false,
        isCustom: true,
      };
      saveCustomNodes([node]);
      return;
    }

    const cleanUuid = manualUuid.trim();
    if (!cleanUuid) {
      setFormError('Please enter UUID.');
      return;
    }
    const cleanSni = manualSni.trim() || undefined;
    const cleanPath = manualPath.trim() || undefined;
    const cleanPubKey = manualPubKey.trim() || undefined;
    if (manualProtocol === 'VLESS' && manualSecurity === 'reality' && !cleanPubKey) {
      setFormError('Reality requires Public Key (pbk).');
      return;
    }

    const protoKey = manualProtocol === 'VMess' ? 'vmess' : 'vless';
    const node: ServerNode = {
      id: editingNode?.id || `custom-${Date.now()}`,
      name: manualName.trim() || `${manualProtocol} ${cleanHost}:${port}`,
      countryCode: editingNode?.countryCode || 'sg',
      countryName: editingNode?.countryName || 'SG',
      protocol: manualProtocol,
      protocolKey: protoKey,
      badgeLabel: manualProtocol,
      port,
      host: cleanHost,
      uuid: cleanUuid,
      sni: cleanSni,
      wsHost: cleanSni,
      path: cleanPath,
      publicKey: cleanPubKey,
      shortId: manualShortId.trim() || undefined,
      fingerprint: editingNode?.fingerprint,
      flow: editingNode?.flow,
      alpn: editingNode?.alpn,
      alterId: Number(manualAlterId) || 0,
      vmessSecurity: manualVmessSec.trim() || 'auto',
      encryption: editingNode?.encryption || 'none',
      allowInsecure: editingNode?.allowInsecure ?? false,
      transport: manualTransport,
      security: manualSecurity,
      subtitle: `${manualProtocol} • ${manualTransport.toUpperCase()} / ${manualSecurity.toUpperCase()} • :${port}`,
      info: `${manualProtocol} • ${manualTransport.toUpperCase()} / ${manualSecurity.toUpperCase()} • :${port}`,
      pingMs: editingNode?.pingMs ?? 0,
      isProtected: editingNode?.isProtected ?? false,
      isCustom: true,
    };
    saveCustomNodes([node]);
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
      <header className="relative px-3.5 py-2.5 flex items-center justify-between bg-[#0B1015] shrink-0 z-20">
        <div className="flex items-center gap-2 min-w-0">
          <button
            type="button"
            aria-label="Open Navigation Drawer"
            onClick={() => setDrawerOpen(true)}
            className={`w-9 h-9 rounded-full flex items-center justify-center hover:bg-[#131B24] transition-colors shrink-0 ${
              isAdminMode ? 'text-[#FFB300]' : 'text-slate-200'
            }`}
          >
            <Menu className="w-5 h-5" />
          </button>
          <div
            className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 border ${
              isAdminMode
                ? 'bg-[#FFB300]/15 border-[#FFB300]/40'
                : 'bg-[#00E676]/15 border-[#00E676]/35'
            }`}
          >
            <Shield className={`w-4 h-4 ${isAdminMode ? 'text-[#FFB300]' : 'text-[#00E676]'}`} />
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-1.5">
              <h1 className="text-[14px] font-extrabold text-slate-50 tracking-tight truncate">
                PAO V2Ray NET
              </h1>
              <span className="px-1.5 py-0.5 rounded-[5px] bg-[#00B8D4]/15 border border-[#00B8D4]/50 text-[#00B8D4] text-[8px] font-bold tracking-wider shrink-0">
                NO ADS
              </span>
              {isAdminMode && (
                <span className="px-1.5 py-0.5 rounded-[5px] bg-[#FFB300]/20 border border-[#FFB300]/70 text-[#FFB300] text-[8px] font-extrabold tracking-wider shrink-0">
                  ADMIN
                </span>
              )}
            </div>
            <p className="text-[10px] text-slate-400 truncate">
              Xray, SSH WS &amp; SlowDNS • VLESS / VMess / SS / SSH / DNSTT
            </p>
          </div>
        </div>

        {/* 3-dot Overflow Menu */}
        <div className="relative shrink-0">
          <button
            type="button"
            aria-label="More Options"
            onClick={() => setMenuOpen((o) => !o)}
            className="w-9 h-9 rounded-full flex items-center justify-center text-slate-200 hover:bg-[#131B24] transition-colors"
          >
            <MoreVertical className="w-5 h-5" />
          </button>

          {menuOpen && (
            <>
              <div className="fixed inset-0 z-20" onClick={() => setMenuOpen(false)} />
              <div className="absolute right-0 top-10 z-30 w-52 rounded-xl bg-[#18222D] border border-[#1F2B38] shadow-xl py-1.5">
                {isAdminMode && (
                  <>
                    <button
                      type="button"
                      onClick={() => {
                        setMenuOpen(false);
                        openCustomServerModal('manual');
                      }}
                      className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                    >
                      <Plus className="w-4 h-4 text-[#FFB300]" />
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
                      <span>Import URI Config</span>
                    </button>
                  </>
                )}
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
                    setVipImportError(null);
                    setActiveModal('import_vip');
                  }}
                  className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                >
                  <Download className="w-4 h-4 text-[#00E676]" />
                  <span>Import VIP Config</span>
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
            {!selectedServer
              ? 'NO NODE'
              : !isAdminMode && selectedServer.isProtected
                ? `${selectedServer.badgeLabel} VIP`
                : `${selectedServer.badgeLabel} :${selectedServer.port}`}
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
              {selectedServer?.isCustom && isAdminMode && (
                <span className="text-[10px] font-bold text-[#00E676] shrink-0">
                  · Custom
                </span>
              )}
            </div>
            <div className="text-xs text-slate-400 truncate mt-0.5">
              {!selectedServer
                ? 'Import VIP Config from menu or Update to sync'
                : !isAdminMode && selectedServer.isProtected
                  ? [
                      'Protected VIP Config',
                      selectedServer.expiresAt ? `Exp: ${selectedServer.expiresAt}` : null,
                      selectedServer.adminNote || null,
                    ]
                      .filter(Boolean)
                      .join(' • ')
                  : selectedServer.subtitle}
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
              onClick={() => {
                if (isAdminMode) {
                  setLogExpanded((v) => !v);
                } else {
                  showToast('Logs are hidden in User Mode');
                }
              }}
              className="flex-1 px-3 py-2.5 flex items-center gap-2.5 text-left min-w-0 hover:bg-[#18222D]/60 transition-colors"
            >
              <span
                className="w-2 h-2 rounded-full shrink-0"
                style={{ backgroundColor: accentHex }}
              />
              <div className="flex-1 min-w-0">
                <div className="text-xs font-semibold text-slate-100 truncate">
                  {isAdminMode
                    ? `${logStatusWord} • Connection Log (${logs.length})`
                    : `${logStatusWord} • Tunnel Status`}
                </div>
                <div className="text-[10px] font-mono text-slate-400 truncate">
                  {isAdminMode
                    ? `[${latestLog.timestamp}] ${latestLog.message}`
                    : connectionState === 'CONNECTED'
                      ? 'Encrypted VPN tunnel active'
                      : connectionState === 'CONNECTING'
                        ? 'Establishing encrypted VPN tunnel...'
                        : 'Ready • Select a VIP or subscription node'}
                </div>
              </div>
              {isAdminMode ? (
                logExpanded ? (
                  <ChevronDown className="w-4 h-4 text-slate-400 shrink-0" />
                ) : (
                  <ChevronUp className="w-4 h-4 text-slate-400 shrink-0" />
                )
              ) : (
                <Lock className="w-3.5 h-3.5 text-slate-500 shrink-0" />
              )}
            </button>

            {isAdminMode && logExpanded && (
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

          {isAdminMode && logExpanded && (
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
                      : entry.level === 'CORE' || entry.level === 'SLOWDNS'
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
                  VLESS · VMess · Shadowsocks · SSH WS · SlowDNS
                </p>
              </div>
              <div className="flex items-center gap-1.5 shrink-0">
                {isAdminMode && (
                  <button
                    type="button"
                    aria-label="Add Custom Server"
                    onClick={() => openCustomServerModal('link_file')}
                    className="h-8 px-2.5 rounded-full bg-[#FFB300]/15 border border-[#FFB300]/60 flex items-center gap-1 text-[#FFB300] text-xs font-bold hover:bg-[#FFB300]/25 whitespace-nowrap"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    <span>Add</span>
                  </button>
                )}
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
              {PROTOCOL_FILTERS.map((item) => {
                const isSelected = protocolFilter === item.value;
                return (
                  <button
                    key={item.value}
                    type="button"
                    onClick={() => setProtocolFilter(item.value)}
                    className={`px-3 py-1 rounded-full text-[11px] font-bold whitespace-nowrap transition-colors ${
                      isSelected
                        ? 'bg-[#00E676] text-[#0B1015]'
                        : 'bg-[#131B24] text-slate-400 border border-[#1F2B38] hover:text-slate-200'
                    }`}
                  >
                    {item.label}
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
                      ? isAdminMode
                        ? 'Tap + Add above to paste vless://, vmess://, ss://, ssh://, slowdns:// links or tap Update in the bottom bar to sync your subscription URL.'
                        : 'Open the side menu to Import VIP Config (.pao / .vip) or tap Update in the bottom bar to sync servers.'
                      : `No servers found for ${protocolFilter}. Switch filter to All.`}
                  </p>
                </div>
              ) : (
                filteredServers.map((node) => {
                  const isCurrent = selectedServer !== null && node.id === selectedServer.id;
                  const shouldMask = !isAdminMode && node.isProtected;
                  const endpointMeta = shouldMask
                    ? [
                        'Locked • End-to-End Encrypted',
                        node.expiresAt ? `Exp: ${node.expiresAt}` : null,
                        node.adminNote || null,
                      ]
                        .filter(Boolean)
                        .join(' · ')
                    : node.protocol === 'SlowDNS'
                      ? [
                          `DNS: ${node.dnsResolver || node.host} (${(node.dnsMode || 'udp').toUpperCase()})`,
                          node.nameserver ? `NS: ${node.nameserver}` : null,
                        ]
                          .filter(Boolean)
                          .join(' · ')
                      : [
                          node.host,
                          node.proxyHost ? `Proxy: ${node.proxyHost}:${node.proxyPort ?? node.port}` : null,
                          node.sni ? `SNI: ${node.sni}` : null,
                          node.path ? `Path: ${node.path}` : null,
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
                          {node.isCustom && isAdminMode && (
                            <span className="text-[10px] font-bold text-[#00E676] shrink-0">
                              · Custom
                            </span>
                          )}
                        </div>
                        <div className="text-[11px] text-slate-400 truncate mt-0.5">
                          {shouldMask ? 'Protected VIP Config' : node.subtitle}
                        </div>
                        <div className="text-[10px] font-mono text-slate-500 truncate mt-0.5">
                          {endpointMeta}
                        </div>
                      </div>

                      <div className="flex flex-col items-end shrink-0">
                        <span className="px-2 py-0.5 rounded-full border border-[#00B8D4]/70 text-[#00B8D4] text-[10px] font-bold font-mono">
                          {shouldMask
                            ? `${node.badgeLabel} VIP`
                            : `${node.badgeLabel} :${node.port}`}
                        </span>
                        <div className="mt-1 flex items-center gap-1.5">
                          {node.isCustom && isAdminMode ? (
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
                              className={`text-[11px] font-mono tabular-nums font-bold ${
                                node.isProtected ? 'text-[#2979FF]' : 'text-[#00B8D4]'
                              }`}
                            >
                              {node.isProtected ? 'VIP' : node.pingMs > 0 ? `${node.pingMs} ms` : 'SUB'}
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

      {/* 2-Tab Add / Import Server BottomSheet (Admin Only) */}
      {activeModal === 'custom' && isAdminMode && (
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
                  VLESS · VMess · Shadowsocks · SSH WS · SlowDNS · .pao/.vip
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

            {/* 2-Tab Switcher */}
            <div className="mt-3 grid grid-cols-2 gap-1 p-1 rounded-xl bg-[#131B24] border border-[#1F2B38] shrink-0">
              {(
                [
                  ['link_file', 'Link / File'],
                  ['manual', 'Manual Config'],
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
                  className={`py-2 px-2 rounded-lg text-[11px] font-bold transition-colors truncate ${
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
                  <p className="text-[11px] text-slate-400 leading-relaxed">
                    Paste <span className="font-mono text-slate-200">vless://</span>,{' '}
                    <span className="font-mono text-slate-200">vmess://</span>,{' '}
                    <span className="font-mono text-slate-200">ss://</span>,{' '}
                    <span className="font-mono text-slate-200">ssh://</span>,{' '}
                    <span className="font-mono text-slate-200">slowdns://</span>, or{' '}
                    <span className="font-mono text-slate-200">paolock://</span> links.
                  </p>
                  <textarea
                    rows={4}
                    value={uriInput}
                    onChange={(e) => {
                      setUriInput(e.target.value);
                      setFormError(null);
                    }}
                    placeholder="vless://uuid@host:80?type=ws&security=none&host=cdn.host#VLESS-80&#10;ssh://user:pass@host:80?proxy=cdn.host:80#SSH-WS&#10;slowdns://ns.example.com?dns=1.1.1.1:53&mode=udp&pubkey=KEY#SlowDNS"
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

                  {(editingNode || selectedServer) && (
                    <div className="pt-2 border-t border-[#1F2B38]">
                      <div className="text-[10px] font-semibold text-slate-400 mb-1.5">
                        Lock / Export Active Node ({(editingNode || selectedServer)!.name})
                      </div>
                      <div className="grid grid-cols-2 gap-2">
                        <button
                          type="button"
                          onClick={() => void handleCopyLockedNode((editingNode || selectedServer)!)}
                          className="py-2 rounded-xl border border-[#2979FF]/55 bg-[#131B24] text-[11px] font-semibold text-slate-200 flex items-center justify-center gap-1.5"
                        >
                          <Lock className="w-3.5 h-3.5 text-[#2979FF]" />
                          <span>Copy paolock://</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDownloadPaoFile((editingNode || selectedServer)!)}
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

              {customTab === 'manual' && (
                <>
                  <div>
                    <div className="text-[10px] font-semibold text-slate-400 mb-1">
                      Protocol
                    </div>
                    <div className="flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1">
                      {PROTOCOL_FILTERS.filter((p) => p.value !== 'All').map((p) => {
                        const proto = p.value as VpnProtocol;
                        const active = manualProtocol === proto;
                        return (
                          <button
                            key={proto}
                            type="button"
                            onClick={() => {
                              setManualProtocol(proto);
                              setFormError(null);
                              if (proto === 'VMess' && manualSecurity === 'reality') {
                                setManualSecurity('none');
                              }
                            }}
                            className={`px-3 py-1 rounded-full text-[11px] font-bold whitespace-nowrap transition-colors ${
                              active
                                ? 'bg-[#00E676] text-[#0B1015]'
                                : 'bg-[#131B24] text-slate-400 border border-[#1F2B38]'
                            }`}
                          >
                            {p.label}
                          </button>
                        );
                      })}
                    </div>
                  </div>

                  <input
                    type="text"
                    value={manualName}
                    onChange={(e) => setManualName(e.target.value)}
                    placeholder="Server Name (Optional)"
                    className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs text-slate-100 placeholder:text-slate-600"
                  />

                  {manualProtocol !== 'SlowDNS' && (
                    <>
                      <div className="grid grid-cols-3 gap-2">
                        <input
                          type="text"
                          value={manualHost}
                          onChange={(e) => setManualHost(e.target.value)}
                          placeholder={manualProtocol === 'SSH WS' ? 'SSH Host / IP' : 'Host / IP'}
                          className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <input
                          type="text"
                          value={manualPort}
                          onChange={(e) => setManualPort(e.target.value.replace(/\D/g, '').slice(0, 5))}
                          placeholder={manualProtocol === 'SSH WS' ? 'SSH Port' : 'Port'}
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                      </div>

                      <div>
                        <div className="text-[10px] font-semibold text-slate-400 mb-1">
                          {manualProtocol === 'SSH WS' ? 'Quick SSH Port' : 'Quick Port'}
                        </div>
                        <div className="flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1">
                          {(manualProtocol === 'SSH WS' ? SSH_QUICK_PORTS : QUICK_PORTS).map((qp) => (
                            <button
                              key={qp}
                              type="button"
                              onClick={() => setManualPort(qp)}
                              className={`px-2.5 py-1 rounded-full text-[10px] font-bold font-mono whitespace-nowrap transition-colors ${
                                manualPort === qp
                                  ? 'bg-[#00E676] text-[#0B1015]'
                                  : 'bg-[#131B24] text-slate-300 border border-[#1F2B38] hover:border-[#00E676]/50'
                              }`}
                            >
                              {qp}
                            </button>
                          ))}
                        </div>
                      </div>
                    </>
                  )}

                  {manualProtocol === 'SlowDNS' ? (
                    <>
                      <div>
                        <div className="text-[10px] font-semibold text-slate-400 mb-1">
                          DNS Mode
                        </div>
                        <div className="flex items-center gap-1.5">
                          {(
                            [
                              ['udp', 'UDP'],
                              ['doh', 'DoH'],
                              ['dot', 'DoT'],
                            ] as const
                          ).map(([modeKey, label]) => (
                            <button
                              key={modeKey}
                              type="button"
                              onClick={() => setManualDnsMode(modeKey)}
                              className={`px-3 py-1 rounded-full text-[10px] font-bold font-mono whitespace-nowrap transition-colors ${
                                manualDnsMode === modeKey
                                  ? 'bg-[#00E676] text-[#0B1015]'
                                  : 'bg-[#131B24] text-slate-300 border border-[#1F2B38]'
                              }`}
                            >
                              {label}
                            </button>
                          ))}
                        </div>
                      </div>

                      <input
                        type="text"
                        value={manualDnsResolver}
                        onChange={(e) => setManualDnsResolver(e.target.value)}
                        placeholder={
                          manualDnsMode === 'doh'
                            ? 'https://1.1.1.1/dns-query'
                            : manualDnsMode === 'dot'
                              ? '1.1.1.1:853'
                              : 'Custom DNS IP:Port (e.g. 1.1.1.1:53 or SIM DNS)'
                        }
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />

                      <button
                        type="button"
                        onClick={() => {
                          setManualDnsMode('udp');
                          setManualDnsResolver('1.1.1.1:53');
                          setStatusNotice(
                            'Android device builds read SIM/Wi-Fi DNS via ConnectivityManager.getLinkProperties()'
                          );
                          setFormError(null);
                        }}
                        className="w-full py-2 rounded-xl border border-[#00B8D4]/60 bg-[#131B24] hover:bg-[#18222D] text-[11px] font-bold text-[#00B8D4] flex items-center justify-center gap-1.5"
                      >
                        <RefreshCw className="w-3.5 h-3.5" />
                        <span>Auto-Detect Sim DNS</span>
                      </button>

                      <input
                        type="text"
                        value={manualNameserver}
                        onChange={(e) => setManualNameserver(e.target.value)}
                        placeholder="Nameserver (NS Domain, e.g. ns.example.com)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />

                      <input
                        type="text"
                        value={manualPubKey}
                        onChange={(e) => setManualPubKey(e.target.value)}
                        placeholder="Public Key (DNSTT Pubkey)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />

                      <div className="grid grid-cols-5 gap-2">
                        <input
                          type="text"
                          value={manualSshUser}
                          onChange={(e) => setManualSshUser(e.target.value)}
                          placeholder="SSH User (Opt)"
                          className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <div className="col-span-3 relative">
                          <input
                            type={showSshPass ? 'text' : 'password'}
                            value={manualSshPass}
                            onChange={(e) => setManualSshPass(e.target.value)}
                            placeholder="SSH Pass (Opt)"
                            className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none pl-3 pr-8 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <button
                            type="button"
                            aria-label="Toggle SSH Password"
                            onClick={() => setShowSshPass((v) => !v)}
                            className="absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                          >
                            {showSshPass ? (
                              <EyeOff className="w-3.5 h-3.5" />
                            ) : (
                              <Eye className="w-3.5 h-3.5" />
                            )}
                          </button>
                        </div>
                      </div>
                    </>
                  ) : manualProtocol === 'SSH WS' ? (
                    <>
                      <div className="grid grid-cols-5 gap-2">
                        <input
                          type="text"
                          value={manualSshUser}
                          onChange={(e) => setManualSshUser(e.target.value)}
                          placeholder="Username"
                          className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <div className="col-span-3 relative">
                          <input
                            type={showSshPass ? 'text' : 'password'}
                            value={manualSshPass}
                            onChange={(e) => setManualSshPass(e.target.value)}
                            placeholder="SSH Password"
                            className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none pl-3 pr-8 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <button
                            type="button"
                            aria-label="Toggle SSH Password"
                            onClick={() => setShowSshPass((v) => !v)}
                            className="absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                          >
                            {showSshPass ? (
                              <EyeOff className="w-3.5 h-3.5" />
                            ) : (
                              <Eye className="w-3.5 h-3.5" />
                            )}
                          </button>
                        </div>
                      </div>

                      <div className="grid grid-cols-3 gap-2">
                        <input
                          type="text"
                          value={manualProxyHost}
                          onChange={(e) => setManualProxyHost(e.target.value)}
                          placeholder="HTTP Proxy Host (Opt)"
                          className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <input
                          type="text"
                          value={manualProxyPort}
                          onChange={(e) =>
                            setManualProxyPort(e.target.value.replace(/\D/g, '').slice(0, 5))
                          }
                          placeholder="Proxy Port"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                      </div>

                      <div>
                        <div className="text-[10px] font-semibold text-slate-400 mb-1">
                          Quick Proxy Port
                        </div>
                        <div className="flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1">
                          {SSH_QUICK_PORTS.map((qp) => (
                            <button
                              key={`proxy-${qp}`}
                              type="button"
                              onClick={() => setManualProxyPort(qp)}
                              className={`px-2.5 py-1 rounded-full text-[10px] font-bold font-mono whitespace-nowrap transition-colors ${
                                manualProxyPort === qp
                                  ? 'bg-[#00E676] text-[#0B1015]'
                                  : 'bg-[#131B24] text-slate-300 border border-[#1F2B38] hover:border-[#00E676]/50'
                              }`}
                            >
                              {qp}
                            </button>
                          ))}
                        </div>
                      </div>

                      <div className="grid grid-cols-5 gap-2 items-center">
                        <input
                          type="text"
                          value={manualSni}
                          onChange={(e) => setManualSni(e.target.value)}
                          placeholder="SNI / Bug Host"
                          className="col-span-3 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <div className="col-span-2 flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => setManualSshUseTls(false)}
                            className={`flex-1 py-2 rounded-full text-[10px] font-bold transition-colors ${
                              !manualSshUseTls
                                ? 'bg-[#00E676] text-[#0B1015]'
                                : 'bg-[#131B24] text-slate-300 border border-[#1F2B38]'
                            }`}
                          >
                            HTTP/WS
                          </button>
                          <button
                            type="button"
                            onClick={() => setManualSshUseTls(true)}
                            className={`flex-1 py-2 rounded-full text-[10px] font-bold transition-colors ${
                              manualSshUseTls
                                ? 'bg-[#00E676] text-[#0B1015]'
                                : 'bg-[#131B24] text-slate-300 border border-[#1F2B38]'
                            }`}
                          >
                            TLS/SNI
                          </button>
                        </div>
                      </div>

                      <div>
                        <div className="text-[10px] font-semibold text-slate-400 mb-1">
                          Custom Payload (HTTP Injector / SocksHttp)
                        </div>
                        <div className="flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1.5">
                          {PAYLOAD_TAGS.map((tag) => (
                            <button
                              key={tag}
                              type="button"
                              onClick={() => insertPayloadTag(tag)}
                              className="px-2.5 py-1 rounded-full text-[10px] font-bold font-mono whitespace-nowrap bg-[#131B24] text-slate-300 border border-[#1F2B38] hover:border-[#00B8D4] hover:text-[#00B8D4] transition-colors"
                            >
                              {tag}
                            </button>
                          ))}
                        </div>
                        <textarea
                          ref={payloadTextareaRef}
                          rows={4}
                          value={manualPayload}
                          onChange={(e) => setManualPayload(e.target.value)}
                          placeholder={DEFAULT_SSH_PAYLOAD}
                          className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none p-2.5 text-[11px] font-mono text-slate-100 placeholder:text-slate-600"
                        />
                      </div>
                    </>
                  ) : manualProtocol === 'Shadowsocks' ? (
                    <>
                      <div>
                        <div className="text-[10px] font-semibold text-slate-400 mb-1">
                          Cipher (AEAD &amp; 2022)
                        </div>
                        <div className="flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1">
                          {SS_CIPHERS.map((cipherOpt) => (
                            <button
                              key={cipherOpt}
                              type="button"
                              onClick={() => setManualCipher(cipherOpt)}
                              className={`px-2.5 py-1 rounded-full text-[10px] font-bold font-mono whitespace-nowrap transition-colors ${
                                manualCipher === cipherOpt
                                  ? 'bg-[#00E676] text-[#0B1015]'
                                  : 'bg-[#131B24] text-slate-300 border border-[#1F2B38]'
                              }`}
                            >
                              {cipherOpt}
                            </button>
                          ))}
                        </div>
                      </div>
                      <div className="relative">
                        <input
                          type={showSsPass ? 'text' : 'password'}
                          value={manualSsPass}
                          onChange={(e) => setManualSsPass(e.target.value)}
                          placeholder="Shadowsocks Password / Key"
                          className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none pl-3 pr-8 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <button
                          type="button"
                          aria-label="Toggle Shadowsocks Password"
                          onClick={() => setShowSsPass((v) => !v)}
                          className="absolute right-2 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                        >
                          {showSsPass ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                        </button>
                      </div>
                    </>
                  ) : (
                    <>
                      <input
                        type="text"
                        value={manualUuid}
                        onChange={(e) => setManualUuid(e.target.value)}
                        placeholder="UUID (xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx)"
                        className="w-full rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                      />

                      {manualProtocol === 'VMess' && (
                        <div className="grid grid-cols-5 gap-2">
                          <input
                            type="text"
                            value={manualAlterId}
                            onChange={(e) => setManualAlterId(e.target.value.replace(/\D/g, '').slice(0, 4))}
                            placeholder="AlterId (0)"
                            className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <input
                            type="text"
                            value={manualVmessSec}
                            onChange={(e) => setManualVmessSec(e.target.value)}
                            placeholder="Cipher (auto/none)"
                            className="col-span-3 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                        </div>
                      )}

                      <div>
                        <div className="text-[10px] font-semibold text-slate-400 mb-1">
                          Transport
                        </div>
                        <div className="flex items-center gap-1.5 overflow-x-auto dark-scroll pb-1">
                          {TRANSPORTS.map((net) => (
                            <button
                              key={net}
                              type="button"
                              onClick={() => setManualTransport(net)}
                              className={`px-2.5 py-1 rounded-full text-[10px] font-bold font-mono whitespace-nowrap transition-colors ${
                                manualTransport === net
                                  ? 'bg-[#00E676] text-[#0B1015]'
                                  : 'bg-[#131B24] text-slate-300 border border-[#1F2B38]'
                              }`}
                            >
                              {net.toUpperCase()}
                            </button>
                          ))}
                        </div>
                      </div>

                      <div>
                        <div className="text-[10px] font-semibold text-slate-400 mb-1">
                          Security
                        </div>
                        <div className="flex items-center gap-1.5">
                          {(manualProtocol === 'VLESS' ? ['none', 'tls', 'reality'] : ['none', 'tls']).map(
                            (sec) => (
                              <button
                                key={sec}
                                type="button"
                                onClick={() => setManualSecurity(sec)}
                                className={`px-2.5 py-1 rounded-full text-[10px] font-bold font-mono whitespace-nowrap transition-colors ${
                                  manualSecurity === sec
                                    ? 'bg-[#00E676] text-[#0B1015]'
                                    : 'bg-[#131B24] text-slate-300 border border-[#1F2B38]'
                                }`}
                              >
                                {sec.toUpperCase()}
                              </button>
                            )
                          )}
                        </div>
                      </div>

                      <div className="grid grid-cols-2 gap-2">
                        <input
                          type="text"
                          value={manualSni}
                          onChange={(e) => setManualSni(e.target.value)}
                          placeholder="SNI / WS Host"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                        <input
                          type="text"
                          value={manualPath}
                          onChange={(e) => setManualPath(e.target.value)}
                          placeholder="WS Path / Service"
                          className="rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                        />
                      </div>

                      {manualProtocol === 'VLESS' && manualSecurity === 'reality' && (
                        <div className="grid grid-cols-5 gap-2">
                          <input
                            type="text"
                            value={manualPubKey}
                            onChange={(e) => setManualPubKey(e.target.value)}
                            placeholder="Reality Public Key (pbk)"
                            className="col-span-3 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                          <input
                            type="text"
                            value={manualShortId}
                            onChange={(e) => setManualShortId(e.target.value)}
                            placeholder="ShortId (sid)"
                            className="col-span-2 rounded-xl bg-[#131B24] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                          />
                        </div>
                      )}
                    </>
                  )}

                  <button
                    type="button"
                    onClick={handleSaveManualNode}
                    className="w-full py-2.5 rounded-xl bg-[#00E676] text-[#0B1015] text-xs font-extrabold"
                  >
                    {editingNode ? 'Update Server' : 'Save Server'}
                  </button>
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
                <h3 className="text-sm font-bold text-slate-50">PAO VPN Community</h3>
                <p className="text-xs text-slate-400 mt-1.5 leading-relaxed">
                  Join <span className="font-mono text-[#00E676]">@HiInternets</span> on Telegram
                  for daily VLESS, VMess, Shadowsocks, SSH WS, SlowDNS &amp; encrypted VIP Config
                  updates.
                </p>
                <div className="mt-4 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setActiveModal(null);
                      setActiveTab('app');
                    }}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400"
                  >
                    Close
                  </button>
                  <a
                    href="https://t.me/HiInternets"
                    target="_blank"
                    rel="noopener noreferrer"
                    onClick={() => {
                      setActiveModal(null);
                      setActiveTab('app');
                    }}
                    className="px-3.5 py-1.5 rounded-lg text-xs font-bold bg-[#00E676] text-[#0B1015]"
                  >
                    Open @HiInternets
                  </a>
                </div>
              </>
            )}

            {activeModal === 'admin_unlock' && (
              <>
                <div className="flex items-center gap-2">
                  <Lock className="w-4 h-4 text-[#FFB300]" />
                  <h3 className="text-sm font-extrabold text-slate-50">Unlock Admin Mode</h3>
                </div>
                <p className="text-xs text-slate-400 mt-1.5 leading-relaxed">
                  Enter administrator password to unlock Export VIP Config, custom server builder,
                  and raw developer logs.
                </p>
                <div className="relative mt-3">
                  <input
                    type={showAdminPassword ? 'text' : 'password'}
                    value={adminPasswordInput}
                    onChange={(e) => {
                      setAdminPasswordInput(e.target.value);
                      setAdminUnlockError(null);
                    }}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter') void handleUnlockAdminSubmit();
                    }}
                    placeholder="Administrator Password"
                    className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#FFB300] focus:outline-none pl-3 pr-9 py-2 text-xs font-mono text-slate-100"
                  />
                  <button
                    type="button"
                    aria-label="Toggle Admin Password"
                    onClick={() => setShowAdminPassword((v) => !v)}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                  >
                    {showAdminPassword ? (
                      <EyeOff className="w-3.5 h-3.5" />
                    ) : (
                      <Eye className="w-3.5 h-3.5" />
                    )}
                  </button>
                </div>
                {adminUnlockError && (
                  <div className="mt-2 text-[11px] font-semibold text-[#FF3B30]">
                    {adminUnlockError}
                  </div>
                )}
                <div className="mt-4 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setActiveModal(null)}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400"
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleUnlockAdminSubmit()}
                    className="px-4 py-1.5 rounded-lg text-xs font-extrabold bg-[#FFB300] text-[#0B1015]"
                  >
                    Unlock
                  </button>
                </div>
              </>
            )}

            {activeModal === 'import_vip' && (
              <>
                <div className="flex items-center gap-2">
                  <Download className="w-4 h-4 text-[#00E676]" />
                  <h3 className="text-sm font-bold text-slate-50">Import VIP Config</h3>
                </div>
                <button
                  type="button"
                  onClick={() => void handleCopyDeviceId()}
                  className="mt-2.5 w-full rounded-xl bg-[#0B1015] border border-[#00E676]/35 px-3 py-2 flex items-center justify-between text-left"
                >
                  <div>
                    <div className="text-[9px] font-bold text-slate-400">
                      YOUR DEVICE ID (TAP TO COPY)
                    </div>
                    <div className="text-xs font-extrabold font-mono text-[#00E676]">
                      {deviceId}
                    </div>
                  </div>
                  <Copy className="w-4 h-4 text-[#00E676]" />
                </button>
                <input
                  ref={vipFileInputRef}
                  type="file"
                  accept=".pao,.vip,.txt"
                  onChange={handleVipFileSelected}
                  className="hidden"
                />
                <div className="mt-2.5 grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => vipFileInputRef.current?.click()}
                    className="py-1.5 rounded-lg border border-[#00B8D4]/60 bg-[#0B1015] text-[11px] font-semibold text-[#00B8D4] flex items-center justify-center gap-1.5"
                  >
                    <FolderOpen className="w-3.5 h-3.5" />
                    <span>Pick .pao / .vip</span>
                  </button>
                  <button
                    type="button"
                    onClick={async () => {
                      try {
                        const text = (await navigator.clipboard.readText()).trim();
                        if (text) {
                          setVipImportInput(text);
                          setVipImportError(null);
                        }
                      } catch {
                        setVipImportError('Clipboard read blocked — paste directly below');
                      }
                    }}
                    className="py-1.5 rounded-lg border border-[#1F2B38] bg-[#0B1015] text-[11px] font-semibold text-slate-200 flex items-center justify-center gap-1.5"
                  >
                    <ClipboardPaste className="w-3.5 h-3.5" />
                    <span>Paste</span>
                  </button>
                </div>
                <textarea
                  rows={4}
                  value={vipImportInput}
                  onChange={(e) => {
                    setVipImportInput(e.target.value);
                    setVipImportError(null);
                  }}
                  placeholder="PAOVIP1:... or .pao / .vip file payload"
                  className="mt-2.5 w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none p-2.5 text-[11px] font-mono text-slate-100 placeholder:text-slate-600"
                />
                {vipImportError && (
                  <div className="mt-1.5 text-[11px] font-semibold text-[#FF3B30]">
                    {vipImportError}
                  </div>
                )}
                <div className="mt-3 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setActiveModal(null)}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400"
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleImportVipSubmit()}
                    className="px-4 py-1.5 rounded-lg text-xs font-extrabold bg-[#00E676] text-[#0B1015]"
                  >
                    Import VIP
                  </button>
                </div>
              </>
            )}

            {activeModal === 'export_vip' && isAdminMode && (
              <div className="overflow-y-auto dark-scroll pr-0.5 space-y-2.5">
                <div className="flex items-center gap-2">
                  <Upload className="w-4 h-4 text-[#FFB300]" />
                  <h3 className="text-sm font-extrabold text-slate-50">
                    Export Encrypted VIP Config
                  </h3>
                </div>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => setVipExportAll(false)}
                    className={`px-3 py-1 rounded-full text-[11px] font-bold ${
                      !vipExportAll
                        ? 'bg-[#FFB300] text-[#0B1015]'
                        : 'bg-[#0B1015] text-slate-400 border border-[#1F2B38]'
                    }`}
                  >
                    Active Node
                  </button>
                  <button
                    type="button"
                    onClick={() => setVipExportAll(true)}
                    className={`px-3 py-1 rounded-full text-[11px] font-bold ${
                      vipExportAll
                        ? 'bg-[#FFB300] text-[#0B1015]'
                        : 'bg-[#0B1015] text-slate-400 border border-[#1F2B38]'
                    }`}
                  >
                    All ({servers.length})
                  </button>
                </div>

                <div>
                  <label className="block text-[10px] font-semibold text-slate-400 mb-1">
                    Target Device ID Lock (Optional)
                  </label>
                  <input
                    type="text"
                    value={vipTargetDeviceId}
                    onChange={(e) => setVipTargetDeviceId(e.target.value.toUpperCase())}
                    placeholder="PAO-XXXX-XXXX (blank = any device)"
                    className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#FFB300] focus:outline-none px-3 py-1.5 text-[11px] font-mono text-slate-100"
                  />
                  <div className="mt-1.5 flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => setVipTargetDeviceId('')}
                      className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#0B1015] border border-[#1F2B38] text-slate-300"
                    >
                      Any Device
                    </button>
                    <button
                      type="button"
                      onClick={() => setVipTargetDeviceId(deviceId)}
                      className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#0B1015] border border-[#FFB300]/50 text-[#FFB300]"
                    >
                      Lock My ID
                    </button>
                  </div>
                </div>

                <div>
                  <label className="block text-[10px] font-semibold text-slate-400 mb-1">
                    Expiration Date (Optional yyyy-MM-dd)
                  </label>
                  <input
                    type="text"
                    value={vipExpiresAt}
                    onChange={(e) => setVipExpiresAt(e.target.value)}
                    placeholder="2026-12-31 (blank = never)"
                    className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#FFB300] focus:outline-none px-3 py-1.5 text-[11px] font-mono text-slate-100"
                  />
                  <div className="mt-1.5 flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => setVipExpiresAt(computeFutureDate(7))}
                      className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#0B1015] border border-[#1F2B38] text-slate-300"
                    >
                      +7d
                    </button>
                    <button
                      type="button"
                      onClick={() => setVipExpiresAt(computeFutureDate(30))}
                      className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#0B1015] border border-[#1F2B38] text-slate-300"
                    >
                      +30d
                    </button>
                    <button
                      type="button"
                      onClick={() => setVipExpiresAt('')}
                      className="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-[#0B1015] border border-[#1F2B38] text-slate-300"
                    >
                      Never
                    </button>
                  </div>
                </div>

                <div>
                  <label className="block text-[10px] font-semibold text-slate-400 mb-1">
                    Admin Note (Optional)
                  </label>
                  <input
                    type="text"
                    value={vipAdminNote}
                    onChange={(e) => setVipAdminNote(e.target.value)}
                    placeholder="e.g. VIP 30 Days • @HiInternets"
                    className="w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#FFB300] focus:outline-none px-3 py-1.5 text-[11px] text-slate-100"
                  />
                </div>

                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => void handleDownloadVipFile('pao')}
                    className="py-1.5 rounded-lg border border-[#FFB300]/60 bg-[#0B1015] text-[11px] font-bold text-[#FFB300]"
                  >
                    Save .pao
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleDownloadVipFile('vip')}
                    className="py-1.5 rounded-lg border border-[#FFB300]/60 bg-[#0B1015] text-[11px] font-bold text-[#FFB300]"
                  >
                    Save .vip
                  </button>
                </div>

                {vipExportStatus && (
                  <div className="text-[11px] font-semibold text-[#00E676]">
                    {vipExportStatus}
                  </div>
                )}
                {vipExportError && (
                  <div className="text-[11px] font-semibold text-[#FF3B30]">
                    {vipExportError}
                  </div>
                )}

                <div className="pt-1 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setActiveModal(null)}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400"
                  >
                    Close
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleCopyVipPayload()}
                    className="px-3.5 py-1.5 rounded-lg text-xs font-extrabold bg-[#FFB300] text-[#0B1015]"
                  >
                    Copy Encrypted
                  </button>
                </div>
              </div>
            )}

            {activeModal === 'dev_logs' && isAdminMode && (
              <>
                <div className="flex items-center gap-2">
                  <Terminal className="w-4 h-4 text-[#FFB300]" />
                  <h3 className="text-sm font-extrabold text-slate-50">
                    Developer Logs ({logs.length})
                  </h3>
                </div>
                <div className="mt-2.5 rounded-xl bg-[#070B10] border border-[#1F2B38] p-2.5 max-h-64 overflow-y-auto dark-scroll space-y-1 font-mono text-[10px]">
                  {logs.map((entry) => (
                    <div
                      key={entry.id}
                      className={
                        entry.level === 'OK'
                          ? 'text-[#00E676]'
                          : entry.level === 'WARN'
                            ? 'text-[#FF3B30]'
                            : entry.level === 'CORE' || entry.level === 'SLOWDNS'
                              ? 'text-[#00B8D4]'
                              : 'text-slate-400'
                      }
                    >
                      [{entry.timestamp}] [{entry.level}] {entry.message}
                    </div>
                  ))}
                </div>
                <div className="mt-3 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() =>
                      setLogs([
                        {
                          id: `clr-${Date.now()}`,
                          timestamp: nowTime(),
                          level: 'INFO',
                          message: 'Log buffer cleared',
                        },
                      ])
                    }
                    className="px-3 py-1.5 rounded-lg text-xs font-bold text-[#FF3B30]"
                  >
                    Clear
                  </button>
                  <button
                    type="button"
                    onClick={async () => {
                      const raw = logs
                        .map((l) => `[${l.timestamp}] [${l.level}] ${l.message}`)
                        .join('\n');
                      try {
                        await navigator.clipboard.writeText(raw);
                        showToast(`Copied ${logs.length} log lines`);
                      } catch {
                        showToast('Clipboard blocked by browser');
                      }
                    }}
                    className="px-3.5 py-1.5 rounded-lg text-xs font-extrabold bg-[#FFB300] text-[#0B1015]"
                  >
                    Copy All
                  </button>
                  <button
                    type="button"
                    onClick={() => setActiveModal(null)}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400"
                  >
                    Close
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}

      {/* Slide-out Navigation Drawer Overlay */}
      {drawerOpen && (
        <div className="absolute inset-0 z-50 flex">
          <div className="w-[276px] h-full bg-[#0D1520] border-r border-[#1F2B38] flex flex-col px-4 py-4 shadow-2xl">
            {/* Drawer Header */}
            <div className="flex items-center gap-3 pb-3 border-b border-[#1F2B38]">
              <button
                type="button"
                aria-label="PAO VPN Logo"
                onClick={handleSecretAdminTap}
                className={`w-11 h-11 rounded-xl flex items-center justify-center border transition-colors shrink-0 ${
                  isAdminMode
                    ? 'bg-[#FFB300]/15 border-[#FFB300]/50 text-[#FFB300]'
                    : 'bg-[#00E676]/15 border-[#00E676]/45 text-[#00E676]'
                }`}
              >
                <Shield className="w-6 h-6" />
              </button>
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-1.5">
                  <span className="text-base font-extrabold text-slate-50 tracking-tight">
                    PAO VPN
                  </span>
                  {isAdminMode && (
                    <span className="px-1.5 py-0.5 rounded bg-[#FFB300]/20 border border-[#FFB300]/70 text-[#FFB300] text-[9px] font-extrabold">
                      ADMIN
                    </span>
                  )}
                </div>
                <div className="text-[11px] text-slate-400">Virtual private network</div>
              </div>
              <button
                type="button"
                aria-label="Close Drawer"
                onClick={() => setDrawerOpen(false)}
                className="w-7 h-7 rounded-full flex items-center justify-center text-slate-400 hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {/* Drawer Sections */}
            <div className="flex-1 overflow-y-auto dark-scroll py-3 space-y-4">
              <div className="space-y-1">
                <div className="px-2 text-[10px] font-extrabold tracking-widest text-slate-500">
                  VIP CONFIG &amp; TOOLS
                </div>
                <button
                  type="button"
                  onClick={() => {
                    setDrawerOpen(false);
                    setVipImportError(null);
                    setActiveModal('import_vip');
                  }}
                  className="w-full px-2 py-2 rounded-xl flex items-center gap-3 text-left hover:bg-[#131B24] transition-colors"
                >
                  <div
                    className={`w-8 h-8 rounded-lg flex items-center justify-center ${
                      isAdminMode
                        ? 'bg-[#FFB300]/12 text-[#FFB300]'
                        : 'bg-[#00E676]/12 text-[#00E676]'
                    }`}
                  >
                    <Download className="w-4 h-4" />
                  </div>
                  <span className="text-xs font-semibold text-slate-100">Import VIP Config</span>
                </button>

                {isAdminMode && (
                  <button
                    type="button"
                    onClick={() => {
                      setDrawerOpen(false);
                      setVipExportError(null);
                      setVipExportStatus(null);
                      setActiveModal('export_vip');
                    }}
                    className="w-full px-2 py-2 rounded-xl flex items-center gap-3 text-left hover:bg-[#131B24] transition-colors"
                  >
                    <div className="w-8 h-8 rounded-lg bg-[#FFB300]/12 text-[#FFB300] flex items-center justify-center">
                      <Upload className="w-4 h-4" />
                    </div>
                    <span className="text-xs font-semibold text-slate-100">Export VIP Config</span>
                  </button>
                )}

                <button
                  type="button"
                  onClick={() => void handleCopyDeviceId()}
                  className="w-full px-2 py-2 rounded-xl flex items-center justify-between gap-2 text-left hover:bg-[#131B24] transition-colors"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <div
                      className={`w-8 h-8 rounded-lg flex items-center justify-center shrink-0 ${
                        isAdminMode
                          ? 'bg-[#FFB300]/12 text-[#FFB300]'
                          : 'bg-[#00E676]/12 text-[#00E676]'
                      }`}
                    >
                      <Fingerprint className="w-4 h-4" />
                    </div>
                    <span className="text-xs font-semibold text-slate-100 truncate">
                      My Device ID
                    </span>
                  </div>
                  <span
                    className={`px-1.5 py-0.5 rounded border text-[9px] font-bold font-mono shrink-0 ${
                      isAdminMode
                        ? 'bg-[#FFB300]/10 border-[#FFB300]/40 text-[#FFB300]'
                        : 'bg-[#00E676]/10 border-[#00E676]/40 text-[#00E676]'
                    }`}
                  >
                    {deviceId}
                  </span>
                </button>

                {isAdminMode && (
                  <>
                    <button
                      type="button"
                      onClick={() => {
                        setDrawerOpen(false);
                        setActiveModal('dev_logs');
                      }}
                      className="w-full px-2 py-2 rounded-xl flex items-center gap-3 text-left hover:bg-[#131B24] transition-colors"
                    >
                      <div className="w-8 h-8 rounded-lg bg-[#FFB300]/12 text-[#FFB300] flex items-center justify-center">
                        <Terminal className="w-4 h-4" />
                      </div>
                      <span className="text-xs font-semibold text-slate-100">Developer Logs</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setIsAdminMode(false);
                        setLogExpanded(false);
                        setDrawerOpen(false);
                        showToast('Admin Mode locked');
                      }}
                      className="w-full px-2 py-2 rounded-xl flex items-center gap-3 text-left hover:bg-[#131B24] transition-colors"
                    >
                      <div className="w-8 h-8 rounded-lg bg-[#FFB300]/12 text-[#FFB300] flex items-center justify-center">
                        <LockOpen className="w-4 h-4" />
                      </div>
                      <span className="text-xs font-semibold text-slate-100">Lock Admin Mode</span>
                    </button>
                  </>
                )}
              </div>

              <div className="space-y-1">
                <div className="px-2 text-[10px] font-extrabold tracking-widest text-slate-500">
                  APP &amp; UPDATES
                </div>
                <button
                  type="button"
                  onClick={() => {
                    setDrawerOpen(false);
                    setUrlDraft(updateUrl);
                    setActiveModal('settings');
                  }}
                  className="w-full px-2 py-2 rounded-xl flex items-center gap-3 text-left hover:bg-[#131B24] transition-colors"
                >
                  <div className="w-8 h-8 rounded-lg bg-slate-400/12 text-slate-300 flex items-center justify-center">
                    <Settings className="w-4 h-4" />
                  </div>
                  <span className="text-xs font-semibold text-slate-100">Settings</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setDrawerOpen(false);
                    setUrlDraft(updateUrl);
                    setActiveModal('update');
                    void handleOnlineUpdate(updateUrl);
                  }}
                  className="w-full px-2 py-2 rounded-xl flex items-center gap-3 text-left hover:bg-[#131B24] transition-colors"
                >
                  <div className="w-8 h-8 rounded-lg bg-[#00B8D4]/12 text-[#00B8D4] flex items-center justify-center">
                    <RefreshCw className="w-4 h-4" />
                  </div>
                  <span className="text-xs font-semibold text-slate-100">Check Updates</span>
                </button>
              </div>

              <div className="space-y-1">
                <div className="px-2 text-[10px] font-extrabold tracking-widest text-slate-500">
                  COMMUNITY &amp; SUPPORT
                </div>
                <a
                  href="https://t.me/HiInternets"
                  target="_blank"
                  rel="noopener noreferrer"
                  onClick={() => setDrawerOpen(false)}
                  className="w-full px-2 py-2 rounded-xl flex items-center justify-between gap-2 text-left hover:bg-[#131B24] transition-colors"
                >
                  <div className="flex items-center gap-3">
                    <div className="w-8 h-8 rounded-lg bg-[#29B6F6]/12 text-[#29B6F6] flex items-center justify-center">
                      <Send className="w-4 h-4" />
                    </div>
                    <span className="text-xs font-semibold text-slate-100">Telegram</span>
                  </div>
                  <span className="text-[10px] font-mono text-slate-400">@HiInternets</span>
                </a>
                <a
                  href="https://www.facebook.com/HiInternets"
                  target="_blank"
                  rel="noopener noreferrer"
                  onClick={() => setDrawerOpen(false)}
                  className="w-full px-2 py-2 rounded-xl flex items-center justify-between gap-2 text-left hover:bg-[#131B24] transition-colors"
                >
                  <div className="flex items-center gap-3">
                    <div className="w-8 h-8 rounded-lg bg-[#448AFF]/12 text-[#448AFF] flex items-center justify-center">
                      <Globe className="w-4 h-4" />
                    </div>
                    <span className="text-xs font-semibold text-slate-100">Facebook</span>
                  </div>
                  <span className="text-[10px] font-mono text-slate-400">HiInternets</span>
                </a>
              </div>
            </div>

            {/* Drawer Footer */}
            <button
              type="button"
              onClick={handleSecretAdminTap}
              className={`pt-3 border-t border-[#1F2B38] text-center text-xs font-mono font-semibold ${
                isAdminMode ? 'text-[#FFB300]' : 'text-slate-500 hover:text-slate-300'
              }`}
            >
              Version 1.0
            </button>
          </div>
          <div className="flex-1 bg-black/65 backdrop-blur-[1px]" onClick={() => setDrawerOpen(false)} />
        </div>
      )}

      {/* Confirmation Toast */}
      {toastMessage && (
        <div className="absolute bottom-20 left-1/2 -translate-x-1/2 z-50 px-3.5 py-2 rounded-xl bg-[#18222D] border border-[#00E676]/50 shadow-xl text-[11px] font-semibold text-slate-100 whitespace-nowrap">
          {toastMessage}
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
