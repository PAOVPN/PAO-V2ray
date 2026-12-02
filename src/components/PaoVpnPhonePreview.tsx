import { useEffect, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  LayoutGrid,
  Loader2,
  Lock,
  Megaphone,
  MoreVertical,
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
  LogEntry,
  MOCK_SERVERS,
  PROTOCOL_FILTERS,
  RemoteServerConfigPayload,
  SAMPLE_SERVERS_PAYLOAD,
  ServerNode,
  VpnProtocol,
  formatBytes,
  mapRemotePayloadToServers,
} from '../data/vpnServers';
import { CountryFlag } from './CountryFlag';

type BottomTab = 'app' | 'telegram' | 'update';
type ActiveModal = null | 'servers' | 'import' | 'split' | 'settings' | 'telegram' | 'update';

const STORAGE_KEY_BUNDLE = 'pao_v2ray_cached_servers_v2';
const STORAGE_KEY_URL = 'pao_v2ray_update_url_v2';

function nowTime(): string {
  const d = new Date();
  return d.toTimeString().slice(0, 8);
}

interface CachedLocalBundle {
  version: string;
  announcement: string;
  servers: ServerNode[];
}

function loadInitialBundle(): CachedLocalBundle {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY_BUNDLE);
    if (raw) {
      const parsed = JSON.parse(raw) as CachedLocalBundle;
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
  const initial = loadInitialBundle();

  const [servers, setServers] = useState<ServerNode[]>(initial.servers);
  const [selectedServer, setSelectedServer] = useState<ServerNode>(initial.servers[0]);
  const [announcementVersion, setAnnouncementVersion] = useState<string>(initial.version);
  const [announcementText, setAnnouncementText] = useState<string>(initial.announcement);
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
      message: `Xray-core v1.8.24 initialized • ${initial.servers.length} offline cached nodes`,
    },
  ]);
  const [logExpanded, setLogExpanded] = useState(false);

  const [menuOpen, setMenuOpen] = useState(false);
  const [activeModal, setActiveModal] = useState<ActiveModal>(null);
  const [protocolFilter, setProtocolFilter] = useState<'All' | VpnProtocol>('All');
  const [activeTab, setActiveTab] = useState<BottomTab>('app');

  // Import Config state
  const [importUri, setImportUri] = useState('');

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

  const applyServerBundle = (payload: RemoteServerConfigPayload, sourceLabel: string) => {
    const mapped = mapRemotePayloadToServers(payload);
    if (mapped.length === 0) return;

    const bundle: CachedLocalBundle = {
      version: payload.version || 'v2',
      announcement: payload.announcement || DEFAULT_ANNOUNCEMENT,
      servers: mapped,
    };

    try {
      window.localStorage.setItem(STORAGE_KEY_BUNDLE, JSON.stringify(bundle));
    } catch {
      // Ignore storage quota errors
    }

    setServers(bundle.servers);
    setAnnouncementVersion(bundle.version);
    setAnnouncementText(bundle.announcement);
    setSelectedServer((prev) => bundle.servers.find((s) => s.id === prev.id) ?? bundle.servers[0]);
    setUpdateFeedback(`Synced ${bundle.servers.length} nodes (${bundle.version}) • ${sourceLabel}`);
    appendLog('OK', `Server update applied (${bundle.servers.length} nodes • ${bundle.version})`);
  };

  const handleOnlineUpdate = async (targetUrl: string) => {
    if (isUpdating) return;
    const cleanUrl = targetUrl.trim() || DEFAULT_UPDATE_URL;
    setUpdateUrl(cleanUrl);
    setUrlDraft(cleanUrl);
    try {
      window.localStorage.setItem(STORAGE_KEY_URL, cleanUrl);
    } catch {
      // Ignore
    }

    setIsUpdating(true);
    setUpdateFeedback('Fetching servers.json...');
    appendLog('INFO', `Fetching online config: ${cleanUrl}`);

    const isPlaceholderUrl = cleanUrl.includes('YOUR_USERNAME');
    if (isPlaceholderUrl) {
      window.setTimeout(() => {
        applyServerBundle(SAMPLE_SERVERS_PAYLOAD, 'Saved to local cache');
        setIsUpdating(false);
      }, 900);
      return;
    }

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
      const msg = err instanceof Error ? err.message : 'Network error';
      setUpdateFeedback(`Fetch failed (${msg}) • Using offline cache`);
      appendLog('WARN', `Online update failed (${msg}) — offline cache preserved`);
    } finally {
      setIsUpdating(false);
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
            `VpnService.protect(socket) -> GET ${selectedServer.path || '/'} HTTP/1.1 (Host: ${selectedServer.sni || selectedServer.host}, Upgrade: websocket)`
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
    setSelectedServer(node);
    setActiveModal(null);
    appendLog('INFO', `Selected node: ${node.name} (${node.protocol} :${node.port})`);
    if (connectionState !== 'DISCONNECTED') {
      clearPendingTimers();
      setConnectionState('DISCONNECTED');
      appendLog('WARN', 'Active session closed on node switch');
    }
  };

  const handleImportSubmit = () => {
    const trimmed = importUri.trim();
    const detected: { protocol: VpnProtocol; key: ServerNode['protocolKey']; badge: string } =
      trimmed.toLowerCase().startsWith('vmess://')
        ? { protocol: 'VMess', key: 'vmess', badge: 'VMess' }
        : trimmed.toLowerCase().startsWith('ss://')
          ? { protocol: 'Shadowsocks', key: 'shadowsocks', badge: 'SS-AEAD' }
          : trimmed.toLowerCase().startsWith('ssh://')
            ? { protocol: 'SSH WebSocket', key: 'ssh_ws', badge: 'SSH-WS' }
            : { protocol: 'VLESS', key: 'vless', badge: 'VLESS' };

    const customNode: ServerNode = {
      id: `custom-${Date.now()}`,
      name: 'Imported Custom Node',
      countryCode: 'sg',
      countryName: 'Singapore',
      protocol: detected.protocol,
      protocolKey: detected.key,
      badgeLabel: detected.badge,
      port: 443,
      subtitle: 'Imported URI • Custom Config',
      info: 'Imported URI • Custom Config',
      pingMs: 42,
      host: 'custom.paov2ray.net',
      uuid: 'imported-config',
      isProtected: false,
    };

    const nextList = [customNode, ...servers];
    setServers(nextList);
    setSelectedServer(customNode);
    setImportUri('');
    setActiveModal(null);
    appendLog('OK', `Imported custom profile (${detected.protocol})`);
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
              <div
                className="fixed inset-0 z-20"
                onClick={() => setMenuOpen(false)}
              />
              <div className="absolute right-0 top-11 z-30 w-48 rounded-xl bg-[#18222D] border border-[#1F2B38] shadow-xl py-1.5">
                <button
                  type="button"
                  onClick={() => {
                    setMenuOpen(false);
                    setActiveModal('import');
                  }}
                  className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left text-xs font-medium text-slate-100 hover:bg-[#1F2B38]"
                >
                  <Upload className="w-4 h-4 text-[#00B8D4]" />
                  <span>Import Config</span>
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
              <div>
                <h2 className="text-base font-bold text-slate-50">Select Server Node</h2>
                <p className="text-[11px] text-slate-400">
                  VLESS • VMess • Shadowsocks • WebSocket • SSH-WS • SlowDNS
                </p>
              </div>
              <button
                type="button"
                aria-label="Close Server Selector"
                onClick={() => setActiveModal(null)}
                className="w-8 h-8 rounded-full bg-[#131B24] border border-[#1F2B38] flex items-center justify-center text-slate-300 hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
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
                  .join(' • ');

                return (
                  <button
                    key={node.id}
                    type="button"
                    onClick={() => handleSelectServer(node)}
                    className={`w-full rounded-[14px] p-3 flex items-center gap-3 text-left transition-colors ${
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
                      <div className="mt-1 flex items-center gap-1">
                        <span
                          className={`text-[11px] font-mono tabular-nums ${
                            node.pingMs < 80 ? 'text-[#00E676]' : 'text-[#FFD60A]'
                          }`}
                        >
                          {node.pingMs} ms
                        </span>
                        {isCurrent && (
                          <CheckCircle2 className="w-3.5 h-3.5 text-[#00E676]" />
                        )}
                      </div>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* Overflow & Tab Modals */}
      {activeModal && activeModal !== 'servers' && (
        <div className="absolute inset-0 z-40 bg-black/75 backdrop-blur-[2px] flex items-center justify-center p-5">
          <div className="w-full rounded-2xl bg-[#131B24] border border-[#1F2B38] p-4 shadow-2xl">
            {activeModal === 'update' && (
              <>
                <h3 className="text-sm font-bold text-slate-50">
                  Online Server Update
                </h3>
                <p className="text-xs text-slate-400 mt-1 leading-relaxed">
                  Fetches <span className="font-mono text-slate-200">servers.json</span> from
                  your GitHub Raw URL and caches nodes offline.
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

                <div className="mt-3 min-h-[24px] flex items-center gap-2 text-xs font-mono">
                  {isUpdating ? (
                    <>
                      <Loader2 className="w-4 h-4 animate-spin text-[#00E676] shrink-0" />
                      <span className="text-[#00E676]">
                        Downloading &amp; parsing servers.json...
                      </span>
                    </>
                  ) : (
                    <span className="text-[#00B8D4]">
                      {updateFeedback || `Cached offline nodes: ${servers.length}`}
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
                    disabled={isUpdating}
                    onClick={() => handleOnlineUpdate(urlDraft)}
                    className="px-4 py-1.5 rounded-lg text-xs font-bold bg-[#00E676] text-[#0B1015] disabled:opacity-50"
                  >
                    {isUpdating ? 'Updating...' : 'Update Now'}
                  </button>
                </div>
              </>
            )}

            {activeModal === 'import' && (
              <>
                <h3 className="text-sm font-bold text-slate-50">
                  Import V2Ray / SSH Config
                </h3>
                <p className="text-xs text-slate-400 mt-1">
                  Paste a vless://, vmess://, ss://, or ssh:// URI below.
                </p>
                <input
                  type="text"
                  value={importUri}
                  onChange={(e) => setImportUri(e.target.value)}
                  placeholder="vless://uuid@host:443?..."
                  className="mt-3 w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-xs font-mono text-slate-100 placeholder:text-slate-600"
                />
                <div className="mt-4 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setActiveModal(null)}
                    className="px-3 py-1.5 rounded-lg text-xs font-medium text-slate-400 hover:text-slate-200"
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={handleImportSubmit}
                    className="px-4 py-1.5 rounded-lg text-xs font-bold bg-[#00E676] text-[#0B1015]"
                  >
                    Import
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
                  Server JSON Raw URL
                </label>
                <input
                  type="text"
                  value={urlDraft}
                  onChange={(e) => setUrlDraft(e.target.value)}
                  className="mt-1 w-full rounded-xl bg-[#0B1015] border border-[#1F2B38] focus:border-[#00E676] focus:outline-none px-3 py-2 text-[11px] font-mono text-slate-100"
                />
                <div className="mt-3 space-y-3">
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
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      const clean = urlDraft.trim() || DEFAULT_UPDATE_URL;
                      setUpdateUrl(clean);
                      try {
                        window.localStorage.setItem(STORAGE_KEY_URL, clean);
                      } catch {
                        // Ignore
                      }
                      appendLog('INFO', 'Saved server feed URL');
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
