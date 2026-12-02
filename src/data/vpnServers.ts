export type VpnProtocol =
  | 'VLESS'
  | 'VMess'
  | 'Shadowsocks'
  | 'WebSocket (WS)'
  | 'SSH WebSocket'
  | 'SlowDNS'
  | 'Trojan';

export type JsonProtocolKey =
  | 'vless'
  | 'vmess'
  | 'shadowsocks'
  | 'ws'
  | 'ssh_ws'
  | 'slowdns'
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
  path?: string;
  publicKey?: string;
  dnsServer?: string;
  nameserver?: string;
  customPayload?: string;
  transport?: string;
  security?: string;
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
    path?: string;
    publicKey?: string;
    dnsServer?: string;
    nameserver?: string;
    customPayload?: string;
    transport?: string;
    security?: string;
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
      port: 8080,
      uuid: 'c8f92e41-4a12-4b88-9e77-21f48b9910a3',
      sni: 'cdn.th-bypass.net',
      path: '/vless-ws',
      publicKey: 'm4K8rP2vL9qX0wN7zT5cB3jF6hD1sA8eG4yU2iO9pW0',
      info: 'Port 80 Bypass • Protected Config',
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

export function mapRemotePayloadToServers(
  payload: RemoteServerConfigPayload
): ServerNode[] {
  return payload.servers.map((item, idx) => {
    const key = (item.protocol in PROTOCOL_META ? item.protocol : 'vless') as JsonProtocolKey;
    const meta = PROTOCOL_META[key];
    return {
      id: item.id || `${key}-${item.countryCode}-${idx}`,
      name: item.name,
      countryCode: (item.countryCode || 'th').toLowerCase(),
      countryName: item.countryName || item.countryCode.toUpperCase(),
      protocol: meta.protocol,
      protocolKey: key,
      badgeLabel: meta.badgeLabel,
      port: item.port,
      subtitle: item.info,
      pingMs: item.pingMs ?? 45,
      host: item.host,
      uuid: item.uuid,
      password: item.password,
      sni: item.sni,
      path: item.path,
      publicKey: item.publicKey,
      dnsServer: item.dnsServer,
      nameserver: item.nameserver,
      customPayload: item.customPayload,
      transport: item.transport,
      security: item.security,
      info: item.info,
      isProtected: item.isProtected ?? true,
      isCustom: false,
    };
  });
}

function decodeBase64Flexible(input: string): string {
  const clean = input.trim().replace(/-/g, '+').replace(/_/g, '/');
  const padded = clean.padEnd(clean.length + ((4 - (clean.length % 4)) % 4), '=');
  const bin = atob(padded);
  const bytes = Uint8Array.from(bin, (ch) => ch.charCodeAt(0));
  return new TextDecoder().decode(bytes);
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

export function parseShareUri(
  rawInput: string
): { ok: true; node: ServerNode } | { ok: false; error: string } {
  const raw = rawInput.trim();
  if (!raw) {
    return { ok: false, error: 'Clipboard / URI is empty' };
  }

  try {
    const lower = raw.toLowerCase();
    if (lower.startsWith('vless://')) {
      const parsed = new URL(raw);
      const host = parsed.hostname;
      const port = Number(parsed.port) || 443;
      const uuid = decodeURIComponent(parsed.username);
      if (!host || !uuid) return { ok: false, error: 'Missing host or UUID in vless:// URI' };
      const remark = parsed.hash ? decodeURIComponent(parsed.hash.slice(1)) : `VLESS ${host}`;
      const network = (parsed.searchParams.get('type') || 'tcp').toLowerCase();
      const security =
        (parsed.searchParams.get('security') || (port === 443 || port === 8443 ? 'tls' : 'none')).toLowerCase();
      const sni = parsed.searchParams.get('sni') || parsed.searchParams.get('host') || undefined;
      const path = parsed.searchParams.get('path') || parsed.searchParams.get('serviceName') || undefined;
      const pbk = parsed.searchParams.get('pbk') || undefined;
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
          path,
          publicKey: pbk,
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
      const decoded = decodeBase64Flexible(raw.slice(8));
      const obj = JSON.parse(decoded) as Record<string, string | number | undefined>;
      const host = String(obj.add || '');
      const uuid = String(obj.id || '');
      const port = Number(obj.port) || 443;
      if (!host || !uuid) return { ok: false, error: 'Missing add/id in vmess:// JSON' };
      const remark = String(obj.ps || `VMess ${host}`);
      const network = String(obj.net || 'tcp').toLowerCase();
      const security = obj.tls === 'tls' || obj.tls === 1 ? 'tls' : 'none';
      const sni = obj.sni ? String(obj.sni) : obj.host ? String(obj.host) : undefined;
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
        cred = left.includes(':') ? left : decodeBase64Flexible(left);
        hostPort = right;
      } else {
        const decoded = decodeBase64Flexible(mainPart);
        const [left, right] = decoded.split('@', 2);
        cred = left || '';
        hostPort = right || '';
      }
      const lastColon = hostPort.lastIndexOf(':');
      if (lastColon <= 0) return { ok: false, error: 'Invalid host:port in ss:// URI' };
      const host = hostPort.slice(0, lastColon).replace(/^\[|\]$/g, '');
      const port = Number(hostPort.slice(lastColon + 1));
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
      const parsed = new URL(raw);
      const host = parsed.hostname;
      const port = Number(parsed.port) || 443;
      const password = decodeURIComponent(parsed.username);
      if (!host || !password) return { ok: false, error: 'Missing host or password in trojan:// URI' };
      const remark = parsed.hash ? decodeURIComponent(parsed.hash.slice(1)) : `Trojan ${host}`;
      const network = (parsed.searchParams.get('type') || 'tcp').toLowerCase();
      const security = (parsed.searchParams.get('security') || 'tls').toLowerCase();
      const sni = parsed.searchParams.get('sni') || parsed.searchParams.get('host') || undefined;
      const path = parsed.searchParams.get('path') || undefined;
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

    return { ok: false, error: 'Unsupported URI. Use vless://, vmess://, ss://, or trojan://' };
  } catch {
    return { ok: false, error: 'Could not parse URI configuration' };
  }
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
