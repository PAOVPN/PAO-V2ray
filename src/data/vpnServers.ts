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
  alpn?: string;
  alterId?: number;
  vmessSecurity?: string;
  encryption?: string;
  cipher?: string;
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
    alpn?: string;
    alterId?: number;
    vmessSecurity?: string;
    encryption?: string;
    cipher?: string;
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

// Default subscription URL placeholder — replace with your own raw JSON, URI list, or Base64 subscription link
export const DEFAULT_UPDATE_URL =
  'https://raw.githubusercontent.com/PAOVPN/PAO-V2ray/main/servers.json';

export const DEFAULT_ANNOUNCEMENT =
  'No servers loaded • Tap + Add to import or Update to sync';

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

export const EMPTY_SERVERS_PAYLOAD: RemoteServerConfigPayload = {
  version: 'v1',
  announcement:
    'Paste your VLESS / VMess / Shadowsocks subscription URL in Settings or Update to sync servers',
  updatedAt: '',
  servers: [],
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
  return payload.servers
    .filter((item) => item.host && item.host.trim() && item.port >= 1 && item.port <= 65535)
    .map((item, idx) => {
      const key = normalizeProtocolKey(item.protocol);
      const meta = PROTOCOL_META[key];
      const validPort = Math.min(65535, Math.max(1, Number(item.port) || 443));
      return {
        id: item.id || `${isCustom ? 'custom' : key}-${item.countryCode || 'sg'}-${Date.now()}-${idx}`,
        name: item.name || `${meta.badgeLabel} ${item.host}`,
        countryCode: (item.countryCode || 'sg').toLowerCase(),
        countryName: item.countryName || (item.countryCode || 'SG').toUpperCase(),
        protocol: meta.protocol,
        protocolKey: key,
        badgeLabel: meta.badgeLabel,
        port: validPort,
        subtitle: item.info || `${meta.protocol} • :${validPort}`,
        pingMs: item.pingMs ?? 0,
        host: item.host.trim(),
        uuid: item.uuid?.trim(),
        password: item.password,
        sni: item.sni?.trim(),
        wsHost: item.wsHost?.trim(),
        path: item.path?.trim(),
        publicKey: item.publicKey?.trim(),
        dnsServer: item.dnsServer?.trim(),
        nameserver: item.nameserver?.trim(),
        customPayload: item.customPayload,
        httpProxy: item.httpProxy?.trim(),
        obfs: item.obfs?.trim(),
        transport: item.transport?.trim().toLowerCase(),
        security: item.security?.trim().toLowerCase(),
        flow: item.flow?.trim(),
        fingerprint: item.fingerprint?.trim(),
        shortId: item.shortId?.trim(),
        alpn: item.alpn?.trim(),
        alterId: item.alterId ?? 0,
        vmessSecurity: item.vmessSecurity?.trim(),
        encryption: item.encryption?.trim(),
        cipher: item.cipher?.trim(),
        info: item.info || `${meta.protocol} • :${validPort}`,
        isProtected: item.isProtected ?? false,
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
  const beforeFrag = fragIdx >= 0 ? afterScheme.substring(0, fragIdx) : afterScheme;
  const fragment = fragIdx >= 0 ? decodeURIComponent(afterScheme.substring(fragIdx + 1)) : '';
  const queryIdx = beforeFrag.indexOf('?');
  const authority = queryIdx >= 0 ? beforeFrag.substring(0, queryIdx) : beforeFrag;
  const rawQuery = queryIdx >= 0 ? beforeFrag.substring(queryIdx + 1) : '';
  const params = new URLSearchParams(rawQuery);
  const atIdx = authority.lastIndexOf('@');
  const userInfo = atIdx >= 0 ? decodeURIComponent(authority.substring(0, atIdx)) : '';
  const hostPort = (atIdx >= 0 ? authority.substring(atIdx + 1) : authority).split('/')[0];

  let host = hostPort;
  let port = defaultPort;
  if (hostPort.startsWith('[')) {
    const closeBracket = hostPort.indexOf(']');
    host = hostPort.substring(1, closeBracket);
    const portPart = hostPort.substring(closeBracket + 1).replace(/^:/, '');
    if (portPart) {
      const p = Number(portPart);
      if (Number.isInteger(p) && p >= 1 && p <= 65535) {
        port = p;
      } else {
        port = -1;
      }
    }
  } else {
    const colon = hostPort.lastIndexOf(':');
    if (colon > 0) {
      host = hostPort.substring(0, colon);
      const p = Number(hostPort.substring(colon + 1));
      if (Number.isInteger(p) && p >= 1 && p <= 65535) {
        port = p;
      } else {
        port = -1;
      }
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
      if (port < 1 || port > 65535) return { ok: false, error: 'Port must be between 1 and 65535' };
      const remark = fragment || `VLESS ${host}:${port}`;
      const rawType = (params.get('type') || 'tcp').toLowerCase();
      const network = rawType === 'websocket' ? 'ws' : rawType === 'raw' ? 'tcp' : rawType;
      const pbk = params.get('pbk') || undefined;
      const security =
        (
          params.get('security') ||
          (pbk ? 'reality' : [443, 2053, 2083, 2087, 2096, 8443].includes(port) ? 'tls' : 'none')
        ).toLowerCase();
      const wsHost = params.get('host') || undefined;
      const sni = params.get('sni') || wsHost || undefined;
      const path = params.get('path') || params.get('serviceName') || undefined;
      const flow = params.get('flow') || undefined;
      const fingerprint = params.get('fp') || undefined;
      const shortId = params.get('sid') || undefined;
      const alpn = params.get('alpn') || undefined;
      const encryption = params.get('encryption') || 'none';
      const country = inferCountryCode(remark, host);
      return {
        ok: true,
        node: {
          id: `custom-${Date.now()}`,
          name: remark,
          countryCode: country,
          countryName: country.toUpperCase(),
          protocol: 'VLESS',
          protocolKey: 'vless',
          badgeLabel: 'VLESS',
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
          alpn,
          encryption,
          transport: network,
          security,
          subtitle: `VLESS • ${network.toUpperCase()} / ${security.toUpperCase()} • :${port}`,
          info: `VLESS • ${network.toUpperCase()} / ${security.toUpperCase()} • :${port}`,
          pingMs: 0,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('vmess://')) {
      const after = raw.slice(8).trim();
      const encoded = after.split('#')[0];
      const fallbackRemark = after.includes('#') ? decodeURIComponent(after.split('#')[1] || '') : '';
      const decoded = decodeBase64Flexible(encoded);
      const obj = JSON.parse(decoded) as Record<string, string | number | undefined>;
      const host = String(obj.add || '').trim();
      const uuid = String(obj.id || '').trim();
      const port = Number(obj.port);
      if (!host || !uuid) return { ok: false, error: 'Missing add/id in vmess:// JSON' };
      if (!Number.isInteger(port) || port < 1 || port > 65535) {
        return { ok: false, error: 'Port must be between 1 and 65535' };
      }
      const remark = String(obj.ps || fallbackRemark || `VMess ${host}:${port}`);
      const rawNet = String(obj.net || 'tcp').toLowerCase();
      const network = rawNet === 'websocket' ? 'ws' : rawNet;
      const security = obj.tls === 'tls' || obj.tls === 1 || obj.tls === '1' ? 'tls' : 'none';
      const wsHost = obj.host ? String(obj.host) : undefined;
      const sni = obj.sni ? String(obj.sni) : wsHost;
      const path = obj.path ? String(obj.path) : undefined;
      const fingerprint = obj.fp ? String(obj.fp) : undefined;
      const alpn = obj.alpn ? String(obj.alpn) : undefined;
      const alterId = Number(obj.aid ?? obj.alterId ?? 0) || 0;
      const vmessSecurity = String(obj.scy || obj.security || 'auto');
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
          fingerprint,
          alpn,
          alterId,
          vmessSecurity,
          transport: network,
          security,
          subtitle: `VMess • ${network.toUpperCase()} / ${security.toUpperCase()} • :${port}`,
          info: `VMess • ${network.toUpperCase()} / ${security.toUpperCase()} • :${port}`,
          pingMs: 0,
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
        const atIdx = mainPart.lastIndexOf('@');
        const left = mainPart.slice(0, atIdx);
        const right = mainPart.slice(atIdx + 1);
        const decLeft = decodeURIComponent(left);
        cred = decLeft.includes(':') ? decLeft : decodeBase64Flexible(left);
        hostPort = right;
      } else {
        const decoded = decodeBase64Flexible(mainPart);
        const atIdx = decoded.lastIndexOf('@');
        if (atIdx <= 0) return { ok: false, error: 'Invalid ss:// URI format' };
        cred = decoded.slice(0, atIdx);
        hostPort = decoded.slice(atIdx + 1);
      }
      const cleanHp = hostPort.split('/')[0];
      const lastColon = cleanHp.lastIndexOf(':');
      if (lastColon <= 0) return { ok: false, error: 'Invalid host:port in ss:// URI' };
      const host = cleanHp.slice(0, lastColon).replace(/^\[|\]$/g, '');
      const port = Number(cleanHp.slice(lastColon + 1));
      if (!host || !Number.isInteger(port) || port < 1 || port > 65535) {
        return { ok: false, error: 'Invalid host or port (1-65535) in ss:// URI' };
      }
      const colonIdx = cred.indexOf(':');
      const method = colonIdx > 0 ? cred.slice(0, colonIdx).trim() : 'aes-256-gcm';
      const secret = colonIdx > 0 ? cred.slice(colonIdx + 1) : cred;
      const name = remark || `SS ${host}:${port}`;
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
          password: `${method}:${secret}`,
          cipher: method,
          subtitle: `Shadowsocks • ${method} • :${port}`,
          info: `Shadowsocks • ${method} • :${port}`,
          pingMs: 0,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('trojan://')) {
      const { userInfo: password, host, port, params, fragment } = splitUriParts(raw, 443);
      if (!host || !password) return { ok: false, error: 'Missing host or password in trojan:// URI' };
      if (port < 1 || port > 65535) return { ok: false, error: 'Port must be between 1 and 65535' };
      const remark = fragment || `Trojan ${host}:${port}`;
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
          subtitle: `Trojan • ${network.toUpperCase()} / ${security.toUpperCase()} • :${port}`,
          info: `Trojan • ${network.toUpperCase()} / ${security.toUpperCase()} • :${port}`,
          pingMs: 0,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('ssh://')) {
      const { userInfo, host, port, params, fragment } = splitUriParts(raw, 80);
      if (!host) return { ok: false, error: 'Missing host in ssh:// URI' };
      if (port < 1 || port > 65535) return { ok: false, error: 'Port must be between 1 and 65535' };
      const remark = fragment || `SSH ${host}:${port}`;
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
          pingMs: 0,
          isProtected: false,
          isCustom: true,
        },
      };
    }

    if (lower.startsWith('zivpn://')) {
      const { userInfo, host, port, params, fragment } = splitUriParts(raw, 5667);
      if (!host) return { ok: false, error: 'Missing host in zivpn:// URI' };
      if (port < 1 || port > 65535) return { ok: false, error: 'Port must be between 1 and 65535' };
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
          pingMs: 0,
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
  rawContent: string,
  markAsCustom = true,
  idPrefix = 'custom'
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
          markAsCustom
        );
        if (mapped.length > 0) return { ok: true, nodes: mapped };
      } else if (parsed && typeof parsed === 'object') {
        const obj = parsed as Record<string, unknown>;
        if (Array.isArray(obj.servers)) {
          const mapped = mapRemotePayloadToServers(obj as unknown as RemoteServerConfigPayload, markAsCustom);
          if (mapped.length > 0) return { ok: true, nodes: mapped };
        } else if (typeof obj.host === 'string' && obj.host.trim()) {
          const mapped = mapRemotePayloadToServers(
            {
              version: 'v1',
              announcement: DEFAULT_ANNOUNCEMENT,
              updatedAt: '',
              servers: [obj as unknown as RemoteServerConfigPayload['servers'][number]],
            },
            markAsCustom
          );
          if (mapped.length > 0) return { ok: true, nodes: mapped };
        }
      }
    } catch {
      // Fallback to URI / Base64 parsing
    }
  }

  // Decode Base64-encoded subscription list if rawContent contains no "://"
  let normalizedText = trimmed;
  if (!trimmed.includes('://')) {
    try {
      const decoded = decodeBase64Flexible(trimmed.replace(/\s+/g, ''));
      if (decoded.includes('://')) {
        normalizedText = decoded;
      }
    } catch {
      // Leave raw text as-is
    }
  }

  const lines = normalizedText
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => l && !l.startsWith('#') && !l.startsWith('//'));

  const nodes: ServerNode[] = [];
  let lastError = '';
  const stamp = Date.now();
  lines.forEach((line, idx) => {
    const res = parseShareUri(line);
    if (res.ok) {
      nodes.push({
        ...res.node,
        id: `${idPrefix}-${stamp}-${idx}`,
        isCustom: markAsCustom,
      });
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

export function parseSubscriptionPayload(
  rawBody: string
):
  | { ok: true; version: string; announcement: string; servers: ServerNode[] }
  | { ok: false; error: string } {
  const trimmed = rawBody.trim();
  if (!trimmed) {
    return { ok: false, error: 'Subscription response is empty' };
  }

  if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
    try {
      const parsed = JSON.parse(trimmed) as unknown;
      if (Array.isArray(parsed)) {
        const mapped = mapRemotePayloadToServers(
          { version: 'SYNC', announcement: '', updatedAt: '', servers: parsed as RemoteServerConfigPayload['servers'] },
          false
        );
        if (mapped.length === 0) {
          return { ok: false, error: 'Subscription JSON contains 0 servers' };
        }
        return {
          ok: true,
          version: 'SYNC',
          announcement: `Synced ${mapped.length} servers from JSON subscription`,
          servers: mapped,
        };
      }
      if (parsed && typeof parsed === 'object') {
        const payload = parsed as RemoteServerConfigPayload;
        if (Array.isArray(payload.servers)) {
          const mapped = mapRemotePayloadToServers(payload, false);
          if (mapped.length === 0) {
            return { ok: false, error: 'Subscription returned 0 servers' };
          }
          return {
            ok: true,
            version: payload.version || 'SYNC',
            announcement:
              payload.announcement || `Synced ${mapped.length} servers from subscription`,
            servers: mapped,
          };
        }
      }
    } catch {
      // Fallback to URI/Base64 parsing
    }
  }

  const imported = importConfigText(trimmed, false, 'sub');
  if (!imported.ok) {
    return { ok: false, error: imported.error };
  }
  return {
    ok: true,
    version: 'SUB',
    announcement: `Synced ${imported.nodes.length} servers from subscription feed`,
    servers: imported.nodes,
  };
}

export function formatBytes(bytes: number): string {
  if (bytes <= 0) return '0 B';
  const units = ['B', 'KB', 'MB', 'GB'];
  const exp = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1);
  const val = bytes / Math.pow(1024, exp);
  return `${val < 10 && exp > 0 ? val.toFixed(2) : val < 100 && exp > 0 ? val.toFixed(1) : Math.round(val)} ${units[exp]}`;
}
