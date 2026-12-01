export type VpnProtocol =
  | 'VLESS'
  | 'VMess'
  | 'Shadowsocks'
  | 'WebSocket (WS)'
  | 'SSH WebSocket'
  | 'SlowDNS';

export type JsonProtocolKey =
  | 'vless'
  | 'vmess'
  | 'shadowsocks'
  | 'ws'
  | 'ssh_ws'
  | 'slowdns';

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
  info: string;
  isProtected: boolean;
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
  'https://raw.githubusercontent.com/YOUR_USERNAME/pao-vpn-servers/main/servers.json';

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
];

const PROTOCOL_META: Record<
  JsonProtocolKey,
  { protocol: VpnProtocol; badgeLabel: string }
> = {
  vless: { protocol: 'VLESS', badgeLabel: 'VLESS' },
  vmess: { protocol: 'VMess', badgeLabel: 'VMess' },
  shadowsocks: { protocol: 'Shadowsocks', badgeLabel: 'SS-AEAD' },
  ws: { protocol: 'WebSocket (WS)', badgeLabel: 'WS-CDN' },
  ssh_ws: { protocol: 'SSH WebSocket', badgeLabel: 'SSH-WS' },
  slowdns: { protocol: 'SlowDNS', badgeLabel: 'SlowDNS' },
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
      info: item.info,
      isProtected: item.isProtected ?? true,
    };
  });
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
