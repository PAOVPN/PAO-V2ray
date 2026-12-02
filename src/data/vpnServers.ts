export type VpnProtocol =
  | 'VLESS'
  | 'VMess'
  | 'Shadowsocks'
  | 'WebSocket (WS)'
  | 'SSH WebSocket'
  | 'SlowDNS'
  | 'ZIVPN UDP'
  | 'Trojan';

export type JsonProtocolKey =
  | 'vless'
  | 'vmess'
  | 'shadowsocks'
  | 'ws'
  | 'ssh_ws'
  | 'slowdns'
  | 'zivpn'
  | 'trojan';

export type ConnectionState = 'DISCONNECTED' | 'CONNECTING' | 'CONNECTED';

export interface ServerNode {
  id: string;
  name: string;
  countryCode: string;
  countryName: string;
  protocol: VpnProtocol;
  protocolKey: JsonProtocolKey;
  badgeLabel: string;
  port: number;
  subtitle: string;
  pingMs: number;
  host: string;
  uuid?: string;
  password?: string;
  sni?: string;
  wsHost?: string;
  path?: string;
  publicKey?: string;
  dnsServer?: string;
  nameserver?: string;
  customPayload?: string;
  httpProxy?: string;
  obfs?: string;
  transport?: string;
  security?: string;
  flow?: string;
  fingerprint?: string;
  shortId?: string;
  info: string;
  isProtected: boolean;
  isCustom?: boolean;
}

export interface RemoteServerConfigPayload {
  version: string;
  announcement: string;
  updatedAt: string;
  servers: Array<{
    id?: string;
    name: string;
    countryCode: string;
    countryName?: string;
    protocol: JsonProtocolKey;
    host: string;
    port: number;
    uuid?: string;
    password?: string;
    sni?: string;
    wsHost?: string;
    path?: string;
    publicKey?: string;
    dnsServer?: string;
    nameserver?: string;
    customPayload?: string;
    httpProxy?: string;
    obfs?: string;
    transport?: string;
    security?: string;
    flow?: string;
    fingerprint?: string;
    shortId?: string;
    info: string;
    pingMs?: number;
    isProtected?: boolean;
  }>;
}

export interface LogEntry {
  id: string;
  timestamp: string;
  level: 'INFO' | 'CORE' | 'WARN' | 'OK';
  message: string;
}

export const DEFAULT_UPDATE_URL =
  'https://raw.githubusercontent.com/PAOVPN/PAO-V2ray/main/servers.json';

export const DEFAULT_ANNOUNCEMENT =
  'V2Ray & SSH Server အသစ်များ Update လုပ်ပြီးပါပြီ';

export const PROTOCOL_FILTERS: Array<'All' | VpnProtocol> = [
  'All',
  'VLESS',
  'VMess',
  'Shadowsocks',
  'WebSocket (WS)',
  'SSH WebSocket',
  'SlowDNS',
  'ZIVPN UDP',
  'Trojan',
];

export const PROTOCOL_META: Record<
  JsonProtocolKey,
  { protocol: VpnProtocol; badgeLabel: string }
> = {
  vless: { protocol: 'VLESS', badgeLabel: 'VLESS' },
  vmess: { protocol: 'VMess', badgeLabel: 'VMess' },
  shadowsocks: { protocol: 'Shadowsocks', badgeLabel: 'SS-AEAD' },
  ws: { protocol: 'WebSocket (WS)', badgeLabel: 'WS-CDN' },
  ssh_ws: { protocol: 'SSH WebSocket', badgeLabel: 'SSH-WS' },
  slowdns: { protocol: 'SlowDNS', badgeLabel: 'SlowDNS' },
  zivpn: { protocol: 'ZIVPN UDP', badgeLabel: 'ZIVPN' },
  trojan: { protocol: 'Trojan', badgeLabel: 'Trojan' },
};

export const SAMPLE_SERVERS_PAYLOAD: RemoteServerConfigPayload = {
  version: 'v2',
  announcement:
    'V2Ray & SSH Server အသစ်များ Update လုပ်ပြီးပါပြီ • TH / SG / JP Nodes Ready!',
  updatedAt: '2026-12-01T08:00:00Z',
  servers: [
    {
      id: 'th-03',
      name: 'TH Server 03',
      countryCode: 'th',
      countryName: 'Thailand',
      protocol: 'vless',
      host: 'th03.paov2ray.net',
      port: 443,
      uuid: 'c8f92e41-4a12-4b88-9e77-21f48b9910a3',
      sni: 'cdn.th-bypass.net',
      publicKey: 'm4K8rP2vL9qX0wN7zT5cB3jF6hD1sA8eG4yU2iO9pW0',
      transport: 'tcp',
      security: 'reality',
      flow: 'xtls-rprx-vision',
      info: 'VLESS Reality • Protected Config',
      pingMs: 34,
      isProtected: true,
    },
    {
      id: 'sg-01',
      name: 'SG Gaming 01',
      countryCode: 'sg',
      countryName: 'Singapore',
      protocol: 'vmess',
      host: 'sg01.paov2ray.net',
      port: 443,
      uuid: 'a13d7f09-83c2-49d0-b12e-9901c78e44b2',
      sni: 'sg-edge.paov2ray.net',
      path: '/vmess-grpc',
      transport: 'grpc',
      security: 'tls',
      info: 'TLS + gRPC • Low Latency',
      pingMs: 28,
      isProtected: true,
    },
    {
      id: 'jp-02',
      name: 'JP Tokyo 02',
      countryCode: 'jp',
      countryName: 'Japan',
      protocol: 'shadowsocks',
      host: 'jp02.paov2ray.net',
      port: 8388,
      password: '2022-blake3-aes-256-gcm:pAoV2RayTokyoSecretKey==',
      info: 'AEAD-2022-BLAKE3 • High Speed',
      pingMs: 62,
      isProtected: true,
    },
    {
      id: 'th-07',
      name: 'TH True/DTAC 07',
      countryCode: 'th',
      countryName: 'Thailand',
      protocol: 'ws',
      host: 'ws-th07.paov2ray.net',
      port: 80,
      uuid: 'f74c12a0-5b89-42f1-8d04-77a2b5c91019',
      sni: 'm.trueid.net',
      path: '/ws-cdn-80',
      transport: 'ws',
      security: 'none',
      info: 'CDN WebSocket • Unlimited Data',
      pingMs: 41,
      isProtected: true,
    },
    {
      id: 'sg-ssh',
      name: 'SG SSH-WS VIP',
      countryCode: 'sg',
      countryName: 'Singapore',
      protocol: 'ssh_ws',
      host: 'ssh-sg.paov2ray.net',
      port: 8880,
      password: 'pao-ssh-vip:994120',
      sni: 'sg-ws.paov2ray.net',
      path: '/ssh-ws',
      info: 'Dropbear + WebSocket Tunnel',
      pingMs: 39,
      isProtected: true,
    },
    {
      id: 'id-dns',
      name: 'ID Jakarta DNS',
      countryCode: 'id',
      countryName: 'Indonesia',
      protocol: 'slowdns',
      host: 'id-dns.paov2ray.net',
      port: 5300,
      password: 'pao-slowdns-user',
      publicKey: '7f94b2d8a1c6e30f4a5588991234abcd5678ef90123456789abcdef012345678',
      dnsServer: '1.1.1.1:53',
      nameserver: 'ns1.id.paov2ray.net',
      info: 'UDP 5300 • SlowDNS Fallback Tunnel',
      pingMs: 118,
      isProtected: true,
    },
  ],
};

function normalizeProtocolKey(rawProto?: string): JsonProtocolKey {
  const lower = (rawProto || 'vless').trim().toLowerCase();
  if (lower === 'ss') return 'shadowsocks';
  if (lower === 'ssh' || lower === 'sshws') return 'ssh_ws';
  if (lower === 'dnstt') return 'slowdns';
  if (lower === 'zivpn_udp' || lower === 'hysteria' || lower === 'hysteria2' || lower === 'udp') {
    return 'zivpn';
  }
  return lower in PROTOCOL_META ? (lower as JsonProtocolKey) : 'vless';
}

export function mapRemotePayloadToServers(
  payload: RemoteServerConfigPayload,
  isCustom = false
): ServerNode[] {
  return payload.servers.map((item, idx) => {
    const key = normalizeProtocolKey(item.protocol);
    const meta = PROTOCOL_META[key];
    return {
      id: item.id || `${isCustom ? 'custom' : key}-${item.countryCode || 'sg'}-${Date.now()}-${idx}`,
      name: item.name || `${meta.badgeLabel} ${item.host}`,
      countryCode: (item.countryCode || 'th').toLowerCase(),
      countryName: item.countryName || (item.countryCode || 'TH').toUpperCase(),
      protocol: meta.protocol,
      protocolKey: key,
      badgeLabel: meta.badgeLabel,
      port: item.port || 443,
      subtitle: item.info || `${meta.protocol} • :${item.port || 443}`,
      pingMs: item.pingMs ?? 45,
      host: item.host,
      uuid: item.uuid,
      password: item.password,
      sni: item.sni,
      wsHost: item.wsHost,
      path: item.path,
      publicKey: item.publicKey,
      dnsServer: item.dnsServer,
      nameserver: item.nameserver,
      customPayload: item.customPayload,
      httpProxy: item.httpProxy,
      obfs: item.obfs,
      transport: item.transport,
      security: item.security,
      flow: item.flow,
      fingerprint: item.fingerprint,
      shortId: item.shortId,
      info: item.info || `${meta.protocol} • :${item.port || 443}`,
      isProtected: item.isProtected ?? !isCustom,
      isCustom,
    };
  });
}

function encodeBase64UrlUtf8(text: string): string {
  const bytes = new TextEncoder().encode(text);
  let bin = '';
  bytes.forEach((b) => {
    bin += String.fromCharCode(b);
  });
  return btoa(bin).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function decodeBase64Flexible(input: string): string {
  const clean = input.trim().replace(/-/g, '+').replace(/_/g, '/');
  const padded = clean.padEnd(clean.length + ((4 - (clean.length % 4)) % 4), '=');
  const bin = atob(padded);
  const bytes = Uint8Array.from(bin, (ch) => ch.charCodeAt(0));
  return new TextDecoder().decode(bytes);
}

export function exportLockedConfig(node: ServerNode): string {
  const payload = JSON.stringify({
    ...node,
    isProtected: true,
    isCustom: true,
  });
  return `paolock://${encodeBase64UrlUtf8(payload)}`;
}

function inferCountryCode(name: string, host: string): string {
  const combined = `${name} ${host}`.toLowerCase();
  if (combined.includes('sg') || combined.includes('singapore')) return 'sg';
  if (combined.includes('th') || combined.includes('thailand') || combined.includes('bkk')) return 'th';
  if (combined.includes('jp') || combined.includes('japan') || combined.includes('tokyo')) return 'jp';
  if (combined.includes('id') || combined.includes('indonesia') || combined.includes('jakarta')) return 'id';
  if (combined.includes('us') || combined.includes('usa') || combined.includes('america')) return 'us';
  if (combined.includes('kr') || combined.includes('korea') || combined.includes('seoul')) return 'kr';
  if (combined.includes('uk') || combined.includes('gb') || combined.includes('london')) return 'gb';
  if (combined.includes('de') || combined.includes('germany') || combined.includes('frankfurt')) return 'de';
  if (combined.includes('hk') || combined.includes('hongkong')) return 'hk';
  if (combined.includes('tw') || combined.includes('taiwan')) return 'tw';
  if (combined.includes('my') || combined.includes('malaysia')) return 'my';
  if (combined.includes('vn') || combined.includes('vietnam')) return 'vn';
  return 'sg';
}

function splitUriParts(raw: string, defaultPort: number) {
  const afterScheme = raw.slice(raw.indexOf('://') + 3);
  const fragIdx = afterScheme.indexOf('#');
  const beforeFrag = fragIdx >= 0 ? afterScheme.slice(0, fragIdx) : afterScheme;
  const fragment = fragIdx >= 0 ? decodeURIComponent(afterScheme.slice(fragIdx + 1)) : '';
  const queryIdx = beforeFrag.indexOf('?');
  const authority = queryIdx >= 0 ? beforeFrag.slice(0, queryIdx) : beforeFrag;
  const rawQuery = queryIdx >= 0 ? beforeFrag.slice(queryIdx + 1) : '';
  const params = new URLSearchParams(rawQuery);
  const atIdx = authority.lastIndexOf('@');
  const userInfo = atIdx >= 0 ? decodeURIComponent(authority.slice(0, atIdx)) : '';
  const hostPort = (atIdx >= 0 ? authority.slice(atIdx + 1) : authority).split('/')[0];

  let host = hostPort;
  let port = defaultPort;
  if (hostPort.startsWith('[')) {
    const closeBracket = hostPort.indexOf(']');
    host = hostPort.slice(1, closeBracket);
    const p = Number(hostPort.slice(closeBracket + 1).replace(/^:/, ''));
    if (p > 0) port = p;
  } else {
    const colon = hostPort.lastIndexOf(':');
    if (colon > 0) {
      host = hostPort.slice(0, colon);
      const p = Number(hostPort.slice(colon + 1));
      if (p > 0) port = p;
    }
  }
  return { userInfo, host: host.trim(), port, params, fragment: fragment.trim() };
}

export function parseShareUri(
  rawInput: string
): { ok: true; node: ServerNode } | { ok: false; error: string } {
  const raw = rawInput.trim();
  if (!raw) {
    return { ok: false, error: 'Clipboard / URI is empty' };
  }

  try {
    const lower = raw.toLowerCase();

    if (lower.startsWith('paolock://')) {
      const decoded = decodeBase64Flexible(raw.slice(10));
      const parsed = JSON.parse(decoded) as ServerNode;
      if (!parsed.host) return { ok: false, error: 'Corrupted paolock:// payload' };
      const key = normalizeProtocolKey(parsed.protocolKey || parsed.protocol);
      const meta = PROTOCOL_META[key];
      return {
        ok: true,
        node: {
          ...parsed,
          id: `custom-${Date.now()}`,
          protocol: meta.protocol,
          protocolKey: key,
          badgeLabel: meta.badgeLabel,
          isProtected: true,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('vless://')) {
      const { userInfo: uuid, host, port, params, fragment } = splitUriParts(raw, 443);
      if (!host || !uuid) return { ok: false, error: 'Missing host or UUID in vless:// URI' };
      const remark = fragment || `VLESS ${host}`;
      const network = (params.get('type') || 'tcp').toLowerCase();
      const pbk = params.get('pbk') || undefined;
      const security =
        (params.get('security') || (pbk ? 'reality' : port === 443 || port === 8443 ? 'tls' : 'none')).toLowerCase();
      const wsHost = params.get('host') || undefined;
      const sni = params.get('sni') || wsHost || undefined;
      const path = params.get('path') || params.get('serviceName') || undefined;
      const flow = params.get('flow') || undefined;
      const fingerprint = params.get('fp') || undefined;
      const shortId = params.get('sid') || undefined;
      const key: JsonProtocolKey = network === 'ws' && security === 'none' ? 'ws' : 'vless';
      const country = inferCountryCode(remark, host);
      return {
        ok: true,
        node: {
          id: `custom-${Date.now()}`,
          name: remark,
          countryCode: country,
          countryName: country.toUpperCase(),
          protocol: PROTOCOL_META[key].protocol,
          protocolKey: key,
          badgeLabel: PROTOCOL_META[key].badgeLabel,
          port,
          host,
          uuid,
          sni,
          wsHost,
          path,
          publicKey: pbk,
          flow,
          fingerprint,
          shortId,
          transport: network,
          security,
          subtitle: `Custom Import • ${network.toUpperCase()} / ${security.toUpperCase()}`,
          info: `Custom Import • ${network.toUpperCase()} / ${security.toUpperCase()}`,
          pingMs: 42,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('vmess://')) {
      const after = raw.slice(8).trim();
      const encoded = after.split('#')[0];
      const decoded = decodeBase64Flexible(encoded);
      const obj = JSON.parse(decoded) as Record<string, string | number | undefined>;
      const host = String(obj.add || '').trim();
      const uuid = String(obj.id || '').trim();
      const port = Number(obj.port) || 443;
      if (!host || !uuid) return { ok: false, error: 'Missing add/id in vmess:// JSON' };
      const remark = String(obj.ps || `VMess ${host}`);
      const network = String(obj.net || 'tcp').toLowerCase();
      const security = obj.tls === 'tls' || obj.tls === 1 || obj.tls === '1' ? 'tls' : 'none';
      const wsHost = obj.host ? String(obj.host) : undefined;
      const sni = obj.sni ? String(obj.sni) : wsHost;
      const path = obj.path ? String(obj.path) : undefined;
      const country = inferCountryCode(remark, host);
      return {
        ok: true,
        node: {
          id: `custom-${Date.now()}`,
          name: remark,
          countryCode: country,
          countryName: country.toUpperCase(),
          protocol: 'VMess',
          protocolKey: 'vmess',
          badgeLabel: 'VMess',
          port,
          host,
          uuid,
          sni,
          wsHost,
          path,
          transport: network,
          security,
          subtitle: `Custom VMess • ${network.toUpperCase()} / ${security.toUpperCase()}`,
          info: `Custom VMess • ${network.toUpperCase()} / ${security.toUpperCase()}`,
          pingMs: 42,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('ss://')) {
      const body = raw.slice(5);
      const [mainAndQuery, rawFrag] = body.split('#', 2);
      const remark = rawFrag ? decodeURIComponent(rawFrag) : '';
      const mainPart = mainAndQuery.split('?')[0];
      let cred = '';
      let hostPort = '';
      if (mainPart.includes('@')) {
        const [left, right] = mainPart.split('@', 2);
        const decLeft = decodeURIComponent(left);
        cred = decLeft.includes(':') ? decLeft : decodeBase64Flexible(left);
        hostPort = right;
      } else {
        const decoded = decodeBase64Flexible(mainPart);
        const [left, right] = decoded.split('@', 2);
        cred = left || '';
        hostPort = right || '';
      }
      const cleanHp = hostPort.split('/')[0];
      const lastColon = cleanHp.lastIndexOf(':');
      if (lastColon <= 0) return { ok: false, error: 'Invalid host:port in ss:// URI' };
      const host = cleanHp.slice(0, lastColon).replace(/^\[|\]$/g, '');
      const port = Number(cleanHp.slice(lastColon + 1));
      if (!host || !port) return { ok: false, error: 'Invalid host or port in ss:// URI' };
      const name = remark || `SS ${host}`;
      const method = cred.split(':')[0] || 'aes-256-gcm';
      const country = inferCountryCode(name, host);
      return {
        ok: true,
        node: {
          id: `custom-${Date.now()}`,
          name,
          countryCode: country,
          countryName: country.toUpperCase(),
          protocol: 'Shadowsocks',
          protocolKey: 'shadowsocks',
          badgeLabel: 'SS-AEAD',
          port,
          host,
          password: cred,
          subtitle: `Custom Shadowsocks • ${method}`,
          info: `Custom Shadowsocks • ${method}`,
          pingMs: 42,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('trojan://')) {
      const { userInfo: password, host, port, params, fragment } = splitUriParts(raw, 443);
      if (!host || !password) return { ok: false, error: 'Missing host or password in trojan:// URI' };
      const remark = fragment || `Trojan ${host}`;
      const network = (params.get('type') || 'tcp').toLowerCase();
      const security = (params.get('security') || 'tls').toLowerCase();
      const wsHost = params.get('host') || undefined;
      const sni = params.get('sni') || wsHost || undefined;
      const path = params.get('path') || undefined;
      const country = inferCountryCode(remark, host);
      return {
        ok: true,
        node: {
          id: `custom-${Date.now()}`,
          name: remark,
          countryCode: country,
          countryName: country.toUpperCase(),
          protocol: 'Trojan',
          protocolKey: 'trojan',
          badgeLabel: 'Trojan',
          port,
          host,
          password,
          sni,
          wsHost,
          path,
          transport: network,
          security,
          subtitle: `Custom Trojan • ${network.toUpperCase()} / ${security.toUpperCase()}`,
          info: `Custom Trojan • ${network.toUpperCase()} / ${security.toUpperCase()}`,
          pingMs: 42,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('ssh://')) {
      const { userInfo, host, port, params, fragment } = splitUriParts(raw, 80);
      if (!host) return { ok: false, error: 'Missing host in ssh:// URI' };
      const remark = fragment || `SSH ${host}`;
      const password = userInfo || `${params.get('user') || 'root'}:${params.get('pass') || ''}`;
      const httpProxy = params.get('proxy') || undefined;
      const sni = params.get('sni') || params.get('host') || undefined;
      const path = params.get('path') || '/';
      const payload = params.get('payload') || undefined;
      const country = inferCountryCode(remark, host);
      return {
        ok: true,
        node: {
          id: `custom-${Date.now()}`,
          name: remark,
          countryCode: country,
          countryName: country.toUpperCase(),
          protocol: 'SSH WebSocket',
          protocolKey: 'ssh_ws',
          badgeLabel: 'SSH-WS',
          port,
          host,
          password,
          sni,
          path,
          httpProxy,
          customPayload: payload,
          subtitle: httpProxy ? `SSH Proxy (${httpProxy}) • :${port}` : `SSH Tunnel • :${port}`,
          info: httpProxy ? `SSH Proxy (${httpProxy}) • :${port}` : `SSH Tunnel • :${port}`,
          pingMs: 40,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('zivpn://')) {
      const { userInfo, host, port, params, fragment } = splitUriParts(raw, 5667);
      if (!host) return { ok: false, error: 'Missing host in zivpn:// URI' };
      const remark = fragment || `ZIVPN ${host}`;
      const password = userInfo || params.get('password') || params.get('auth') || '';
      const obfs = params.get('obfs') || undefined;
      const sni = params.get('sni') || host;
      const country = inferCountryCode(remark, host);
      return {
        ok: true,
        node: {
          id: `custom-${Date.now()}`,
          name: remark,
          countryCode: country,
          countryName: country.toUpperCase(),
          protocol: 'ZIVPN UDP',
          protocolKey: 'zivpn',
          badgeLabel: 'ZIVPN',
          port,
          host,
          password,
          obfs,
          sni,
          subtitle: `ZIVPN UDP • :${port}`,
          info: `ZIVPN UDP • :${port}`,
          pingMs: 46,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    return {
      ok: false,
      error: 'Unsupported scheme. Use vless://, vmess://, ss://, trojan://, ssh://, zivpn://, or paolock://',
    };
  } catch {
    return { ok: false, error: 'Could not parse URI configuration' };
  }
}

export function importConfigText(
  rawContent: string
): { ok: true; nodes: ServerNode[] } | { ok: false; error: string } {
  const trimmed = rawContent.trim();
  if (!trimmed) {
    return { ok: false, error: 'Configuration input or file is empty' };
  }

  if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
    try {
      const parsed = JSON.parse(trimmed) as unknown;
      if (Array.isArray(parsed)) {
        const mapped = mapRemotePayloadToServers(
          { version: 'v1', announcement: DEFAULT_ANNOUNCEMENT, updatedAt: '', servers: parsed as RemoteServerConfigPayload['servers'] },
          true
        );
        if (mapped.length > 0) return { ok: true, nodes: mapped };
      } else if (parsed && typeof parsed === 'object') {
        const obj = parsed as Record<string, unknown>;
        if (Array.isArray(obj.servers)) {
          const mapped = mapRemotePayloadToServers(obj as unknown as RemoteServerConfigPayload, true);
          if (mapped.length > 0) return { ok: true, nodes: mapped };
        } else if (typeof obj.host === 'string' && obj.host.trim()) {
          const mapped = mapRemotePayloadToServers(
            {
              version: 'v1',
              announcement: DEFAULT_ANNOUNCEMENT,
              updatedAt: '',
              servers: [obj as unknown as RemoteServerConfigPayload['servers'][number]],
            },
            true
          );
          if (mapped.length > 0) return { ok: true, nodes: mapped };
        }
      }
    } catch {
      // Fallback to line-by-line URI parsing
    }
  }

  const lines = trimmed
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => l && !l.startsWith('#') && !l.startsWith('//'));

  const nodes: ServerNode[] = [];
  let lastError = '';
  lines.forEach((line, idx) => {
    const res = parseShareUri(line);
    if (res.ok) {
      nodes.push({ ...res.node, id: `custom-${Date.now()}-${idx}` });
    } else {
      lastError = res.error;
    }
  });

  if (nodes.length > 0) {
    return { ok: true, nodes };
  }

  return {
    ok: false,
    error:
      lastError ||
      'No valid vless://, vmess://, ss://, trojan://, ssh://, zivpn://, or paolock:// config found',
  };
}

export const MOCK_SERVERS: ServerNode[] = mapRemotePayloadToServers(
  SAMPLE_SERVERS_PAYLOAD
);

export function formatBytes(bytes: number): string {
  if (bytes <= 0) return '0 B';
  const units = ['B', 'KB', 'MB', 'GB'];
  const exp = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1);
  const val = bytes / Math.pow(1024, exp);
  return `${val < 10 && exp > 0 ? val.toFixed(2) : val < 100 && exp > 0 ? val.toFixed(1) : Math.round(val)} ${units[exp]}`;
}
