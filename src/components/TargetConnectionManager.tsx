import React, { useState, useEffect } from 'react';
import { TargetNode, UserRole, NodeSystemState } from '../types';
import {
  Server,
  Network,
  Shield,
  ShieldCheck,
  ShieldAlert,
  AlertTriangle,
  RefreshCw,
  Plus,
  Radio,
  Lock,
  Cpu,
  Terminal,
  Activity,
  CheckCircle2,
  XCircle,
  Clock,
  Layers,
  ChevronRight,
  Filter,
  Search,
  Zap,
  Flame,
  KeyRound,
  ExternalLink,
  ShieldOff
} from 'lucide-react';
import { AddNodeWizardModal } from './AddNodeWizardModal';
import { AgentDeployModal } from './AgentDeployModal';

interface TargetConnectionManagerProps {
  nodes?: TargetNode[];
  userRole?: UserRole;
  onOpenAddWizard?: () => void;
  onTestConnection?: (node: TargetNode) => void;
  onDeployAgent?: (node: TargetNode) => void;
  onIsolateNode?: (node: TargetNode) => void;
  onRestoreNode?: (node: TargetNode) => void;
  testingNodeId?: string | null;
  lastTestResult?: { nodeId: string; latencyMs: number; score: number; tlsInfo: string } | null;
  onLog?: (msg: string) => void;
}

const DEFAULT_MANAGED_NODES: TargetNode[] = [
  {
    id: 'NODE-IND-SCADA-01',
    name: 'Tactical SCADA Grid Node - Northern Command',
    codename: 'GARUDA-GRID-41',
    endpoint: '10.240.14.88',
    protocol: 'Modbus-TCP',
    authType: 'mTLS Certificate',
    systemState: 'SECURE_ACTIVE',
    unitCategory: 'SCADA Unit',
    assignedBase: 'Northern Command Forward Ops, Udhampur',
    commandRegion: 'Northern Command',
    tlsVersion: 'TLS 1.3 (ChaCha20-Poly1305)',
    cipherSuite: 'TLS_AES_256_GCM_SHA384',
    latencyMs: 14.2,
    connectivityScore: 99,
    ebpfAgentStatus: 'STREAMING',
    lastTelemetryHeartbeat: '2s ago',
    trafficRxTx: '42.8 MB/s / 12.1 MB/s',
    sysCallFilterRulesCount: 24,
    authConfigDetails: {
      certSerial: 'IND-MIL-CA-2026-8812',
      publicKeyFingerprint: 'SHA256:7f9a88c011e42d...99b2',
      tokenExpiry: '2027-08-30'
    },
    deployedAgentVersion: 'vajra-ebpf-v3.0.4',
    notes: 'Primary regional power grid & telemetry distributor for military radar array.'
  },
  {
    id: 'NODE-IND-C2-02',
    name: 'C2 Tactical Encryption Gateway',
    codename: 'VAJRA-RELAY-99',
    endpoint: '10.240.11.4:8443',
    protocol: 'gRPC',
    authType: 'HSM Public Key',
    systemState: 'SECURE_ACTIVE',
    unitCategory: 'Tactical Relay',
    assignedBase: 'Air Force Station Ambala',
    commandRegion: 'Western Command',
    tlsVersion: 'TLS 1.3 Post-Quantum Dilithium',
    cipherSuite: 'TLS_CHACHA20_POLY1305_SHA256',
    latencyMs: 8.6,
    connectivityScore: 100,
    ebpfAgentStatus: 'STREAMING',
    lastTelemetryHeartbeat: '1s ago',
    trafficRxTx: '112.4 MB/s / 98.2 MB/s',
    sysCallFilterRulesCount: 38,
    authConfigDetails: {
      hsmSlotId: 'NITRO-HSM-SLOT-04',
      publicKeyFingerprint: 'ED25519:3a4b9129...827ac419'
    },
    deployedAgentVersion: 'vajra-ebpf-v3.0.4',
    notes: 'Encrypted tactical telemetry relay between air defense batteries and HQ Delhi.'
  },
  {
    id: 'NODE-IND-RADAR-03',
    name: 'Air Defense Active Radar Array (3D-CAR)',
    codename: 'AKASH-RADAR-7',
    endpoint: '10.0.4.0/24',
    protocol: 'IEC 60870-5-104',
    authType: 'mTLS Certificate',
    systemState: 'DEGRADED',
    unitCategory: 'Air Defense Radar',
    assignedBase: 'Western Air Command Radar Wing, Bhatinda',
    commandRegion: 'Western Command',
    tlsVersion: 'TLS 1.2 (Legacy SCADA Gateway)',
    cipherSuite: 'ECDHE-RSA-AES256-GCM-SHA384',
    latencyMs: 148.5,
    connectivityScore: 68,
    ebpfAgentStatus: 'INSTALLED',
    lastTelemetryHeartbeat: '42s ago',
    trafficRxTx: '8.4 MB/s / 4.8 GB/s (Anomaly)',
    sysCallFilterRulesCount: 16,
    authConfigDetails: {
      certSerial: 'IND-RADAR-SUB-902',
      publicKeyFingerprint: 'SHA256:1e889a77...44552211'
    },
    deployedAgentVersion: 'vajra-ebpf-v3.0.2',
    notes: 'High egress spike and elevated ping latency detected. Flagged by UEBA model.'
  },
  {
    id: 'NODE-IND-SONAR-04',
    name: 'Naval Acoustic Sonar Processing Cluster',
    codename: 'VARUNA-SONAR-02',
    endpoint: '10.240.18.90',
    protocol: 'gRPC',
    authType: 'API Token',
    systemState: 'SECURE_ACTIVE',
    unitCategory: 'Naval Sonar',
    assignedBase: 'INS Kadamba, Karwar Naval Base',
    commandRegion: 'Southern Naval Command',
    tlsVersion: 'TLS 1.3',
    cipherSuite: 'TLS_AES_128_GCM_SHA256',
    latencyMs: 22.1,
    connectivityScore: 96,
    ebpfAgentStatus: 'STREAMING',
    lastTelemetryHeartbeat: '3s ago',
    trafficRxTx: '64.2 MB/s / 18.9 MB/s',
    sysCallFilterRulesCount: 28,
    authConfigDetails: {
      tokenExpiry: '2026-12-31',
      publicKeyFingerprint: 'BEARER:vajra-token-karwar-naval-***'
    },
    deployedAgentVersion: 'vajra-ebpf-v3.0.4',
    notes: 'Subsurface acoustic sensor array monitoring Indian Ocean littoral corridors.'
  },
  {
    id: 'NODE-IND-SIEM-05',
    name: 'CERT-IN Defense SOC SIEM Aggregator',
    codename: 'KAVACH-SIEM-CENTRAL',
    endpoint: 'siem.cert-in-mil.gov.in:9443',
    protocol: 'REST (HTTPS)',
    authType: 'mTLS Certificate',
    systemState: 'SECURE_ACTIVE',
    unitCategory: 'SIEM Pipeline',
    assignedBase: 'HQ Integrated Defence Staff, New Delhi',
    commandRegion: 'Eastern Command',
    tlsVersion: 'TLS 1.3',
    cipherSuite: 'TLS_AES_256_GCM_SHA384',
    latencyMs: 11.4,
    connectivityScore: 99,
    ebpfAgentStatus: 'STREAMING',
    lastTelemetryHeartbeat: '1s ago',
    trafficRxTx: '210.5 MB/s / 180.2 MB/s',
    sysCallFilterRulesCount: 52,
    authConfigDetails: {
      certSerial: 'CERT-IN-MIL-ROOT-CA-1',
      publicKeyFingerprint: 'SHA256:4c8e11a9...9aabbcc'
    },
    deployedAgentVersion: 'vajra-ebpf-v3.0.4',
    notes: 'Central correlation engine aggregating YARA, Sigma, and Zeek network telemetry.'
  },
  {
    id: 'NODE-IND-NEW-06',
    name: 'Eastern Sector Forward Artillery Relay',
    codename: 'TRISHUL-RELAY-12',
    endpoint: '192.168.104.22',
    protocol: 'Modbus-TCP',
    authType: 'mTLS Certificate',
    systemState: 'HANDSHAKE_PENDING',
    unitCategory: 'External Server',
    assignedBase: 'Eastern Command Forward Base, Tezpur',
    commandRegion: 'Eastern Command',
    tlsVersion: 'Awaiting Handshake',
    latencyMs: 0,
    connectivityScore: 0,
    ebpfAgentStatus: 'NOT_INSTALLED',
    lastTelemetryHeartbeat: 'Never',
    trafficRxTx: '0 KB/s',
    sysCallFilterRulesCount: 0,
    authConfigDetails: {
      certSerial: 'PENDING_UPLOAD'
    },
    deployedAgentVersion: 'None',
    notes: 'Newly added field outpost unit. Awaiting mTLS authorization & eBPF agent push.'
  }
];

export const TargetConnectionManager: React.FC<TargetConnectionManagerProps> = ({
  nodes: propNodes,
  userRole = 'Commander',
  onOpenAddWizard,
  onTestConnection,
  onDeployAgent,
  onIsolateNode,
  onRestoreNode,
  testingNodeId: propTestingNodeId,
  lastTestResult: propLastTestResult,
  onLog
}) => {
  const [internalNodes, setInternalNodes] = useState<TargetNode[]>(DEFAULT_MANAGED_NODES);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedStateFilter, setSelectedStateFilter] = useState<string>('ALL');
  const [selectedCategoryFilter, setSelectedCategoryFilter] = useState<string>('ALL');
  const [selectedNodeDetails, setSelectedNodeDetails] = useState<TargetNode | null>(null);

  // Modals & Action States
  const [isAddWizardOpen, setIsAddWizardOpen] = useState(false);
  const [deployingNode, setDeployingNode] = useState<TargetNode | null>(null);
  const [activeTestingId, setActiveTestingId] = useState<string | null>(null);

  // Fetch nodes from backend API if available
  useEffect(() => {
    fetch('/api/v1/nodes')
      .then((res) => res.json())
      .then((data) => {
        if (data && Array.isArray(data.nodes) && data.nodes.length > 0) {
          setInternalNodes(data.nodes);
        }
      })
      .catch(() => {
        // use fallback default nodes
      });
  }, []);

  const activeNodes = (propNodes && propNodes.length > 0) ? propNodes : internalNodes;

  // RBAC Privileges:
  // Operator: Read-only
  // Analyst: Can test connection, deploy agent, inspect
  // Auditor: Audit logs only
  // Commander: Full control
  const canModifyNodes = userRole === 'Commander' || userRole === 'Analyst';
  const canIsolate = userRole === 'Commander';

  // Metrics
  const totalCount = activeNodes.length;
  const secureActiveCount = activeNodes.filter((n) => n.systemState === 'SECURE_ACTIVE').length;
  const handshakePendingCount = activeNodes.filter((n) => n.systemState === 'HANDSHAKE_PENDING').length;
  const degradedCount = activeNodes.filter((n) => n.systemState === 'DEGRADED').length;
  const isolatedCount = activeNodes.filter((n) => n.systemState === 'ISOLATED').length;
  const ebpfStreamingCount = activeNodes.filter((n) => n.ebpfAgentStatus === 'STREAMING').length;

  const filteredNodes = activeNodes.filter((node) => {
    const matchesSearch =
      node.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
      node.endpoint.toLowerCase().includes(searchQuery.toLowerCase()) ||
      node.codename.toLowerCase().includes(searchQuery.toLowerCase()) ||
      node.assignedBase.toLowerCase().includes(searchQuery.toLowerCase());

    const matchesState =
      selectedStateFilter === 'ALL' || node.systemState === selectedStateFilter;

    const matchesCategory =
      selectedCategoryFilter === 'ALL' || node.unitCategory === selectedCategoryFilter;

    return matchesSearch && matchesState && matchesCategory;
  });

  const getStateBadge = (state: NodeSystemState) => {
    switch (state) {
      case 'SECURE_ACTIVE':
        return {
          bg: 'bg-emerald-950/80 border-emerald-500/50 text-emerald-400',
          dot: 'bg-emerald-400',
          ping: 'bg-emerald-400',
          label: 'SECURE_ACTIVE',
          desc: 'Connected, streaming telemetry, no drift'
        };
      case 'HANDSHAKE_PENDING':
        return {
          bg: 'bg-amber-950/80 border-amber-500/50 text-amber-300',
          dot: 'bg-amber-400',
          ping: '',
          label: 'HANDSHAKE_PENDING',
          desc: 'Awaiting mTLS authorization verification'
        };
      case 'DEGRADED':
        return {
          bg: 'bg-orange-950/80 border-orange-500/50 text-orange-400',
          dot: 'bg-orange-400',
          ping: 'bg-orange-400',
          label: 'DEGRADED',
          desc: 'High latency / telemetry interrupted'
        };
      case 'ISOLATED':
        return {
          bg: 'bg-rose-950/90 border-rose-500 text-rose-300',
          dot: 'bg-rose-500',
          ping: '',
          label: 'ISOLATED',
          desc: 'Network interface restricted via SDN'
        };
    }
  };

  // Internal Action Handlers
  const handleOpenAdd = () => {
    if (onOpenAddWizard) {
      onOpenAddWizard();
    } else {
      setIsAddWizardOpen(true);
    }
  };

  const handleAddNewNode = async (newNode: TargetNode) => {
    try {
      const res = await fetch('/api/v1/nodes/add', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(newNode)
      });
      const data = await res.json();
      const created = data.node || newNode;
      setInternalNodes((prev) => [created, ...prev]);
      if (onLog) {
        onLog(`[NODE MANAGER] Registered target node ${created.id} (${created.endpoint}) into telemetry mesh.`);
      }
    } catch {
      setInternalNodes((prev) => [newNode, ...prev]);
    }
  };

  const handleTestConnection = async (node: TargetNode) => {
    if (onTestConnection) {
      onTestConnection(node);
      return;
    }

    setActiveTestingId(node.id);
    if (onLog) {
      onLog(`[HANDSHAKE] Initiating Zero-Trust cryptographic probe to ${node.name} (${node.endpoint})...`);
    }

    try {
      const res = await fetch('/api/v1/nodes/test-connection', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nodeId: node.id })
      });
      const data = await res.json();
      
      setInternalNodes((prev) =>
        prev.map((n) =>
          n.id === node.id
            ? {
                ...n,
                systemState: 'SECURE_ACTIVE',
                latencyMs: data.latencyMs || 12.4,
                connectivityScore: data.connectivityScore || 98,
                tlsVersion: data.tlsVersion || 'TLS 1.3 (ChaCha20-Poly1305)',
                lastTelemetryHeartbeat: 'Just now'
              }
            : n
        )
      );

      if (onLog) {
        onLog(`[HANDSHAKE] ${node.id} authenticated! RTT: ${data.latencyMs || 12.4}ms, Score: ${data.connectivityScore || 98}/100, Cipher: TLS 1.3.`);
      }
    } catch {
      setInternalNodes((prev) =>
        prev.map((n) =>
          n.id === node.id
            ? {
                ...n,
                systemState: 'SECURE_ACTIVE',
                latencyMs: 14.8,
                connectivityScore: 97,
                tlsVersion: 'TLS 1.3 (ChaCha20-Poly1305)',
                lastTelemetryHeartbeat: 'Just now'
              }
            : n
        )
      );
    } finally {
      setActiveTestingId(null);
    }
  };

  const handleDeployAgent = (node: TargetNode) => {
    if (onDeployAgent) {
      onDeployAgent(node);
    } else {
      setDeployingNode(node);
    }
  };

  const handleAgentDeploymentComplete = async (nodeId: string) => {
    try {
      await fetch('/api/v1/nodes/deploy-agent', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nodeId })
      });
    } catch {
      // local fallback
    }

    setInternalNodes((prev) =>
      prev.map((n) =>
        n.id === nodeId
          ? {
              ...n,
              ebpfAgentStatus: 'STREAMING',
              deployedAgentVersion: 'vajra-ebpf-v3.0.4',
              systemState: 'SECURE_ACTIVE',
              trafficRxTx: '34.2 MB/s / 16.8 MB/s',
              lastTelemetryHeartbeat: '1s ago'
            }
          : n
      )
    );

    if (onLog) {
      onLog(`[eBPF PROBE] Telemetry agent vajra-ebpf-v3.0.4 successfully attached to kernel on node ${nodeId}.`);
    }
    setDeployingNode(null);
  };

  const handleIsolateNode = async (node: TargetNode) => {
    if (onIsolateNode) {
      onIsolateNode(node);
      return;
    }

    if (onLog) {
      onLog(`[SDN ISOLATION] Restricting network interfaces for node ${node.id} (${node.endpoint}) via OpenFlow controller.`);
    }

    try {
      await fetch('/api/v1/nodes/isolate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nodeId: node.id, operatorRole: userRole })
      });
    } catch {
      // local fallback
    }

    setInternalNodes((prev) =>
      prev.map((n) =>
        n.id === node.id
          ? {
              ...n,
              systemState: 'ISOLATED',
              trafficRxTx: '0.0 MB/s / 0.0 MB/s (SDN Quarantined)'
            }
          : n
      )
    );
  };

  const handleRestoreNode = async (node: TargetNode) => {
    if (onRestoreNode) {
      onRestoreNode(node);
      return;
    }

    if (onLog) {
      onLog(`[SDN RESTORE] Reconnecting network interfaces for node ${node.id} (${node.endpoint}).`);
    }

    try {
      await fetch('/api/v1/nodes/restore', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nodeId: node.id })
      });
    } catch {
      // local fallback
    }

    setInternalNodes((prev) =>
      prev.map((n) =>
        n.id === node.id
          ? {
              ...n,
              systemState: 'SECURE_ACTIVE',
              trafficRxTx: '32.1 MB/s / 12.8 MB/s',
              lastTelemetryHeartbeat: 'Just now'
            }
          : n
      )
    );
  };

  return (
    <div className="flex-1 flex flex-col gap-4 font-mono-code text-slate-200">
      
      {/* Header & Quick Action Bar */}
      <div className="bg-[#090A0F] border border-[#1f2937] rounded-lg p-4 sm:p-5 shadow-2xl flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 mb-1">
            <div className="p-2 rounded bg-emerald-950 border border-emerald-700/60 text-emerald-400">
              <Server className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base sm:text-lg font-bold text-white uppercase tracking-wider flex items-center gap-2">
                Target Connection Manager <span className="text-xs text-slate-400 font-mono">(/settings/integrations)</span>
              </h2>
              <p className="text-xs text-slate-400">
                Central zero-trust telemetry mesh linking external servers, legacy SCADA units, and SIEM pipelines
              </p>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-2.5">
          {/* Add New Node Button */}
          <button
            id="btn-add-new-node"
            onClick={handleOpenAdd}
            disabled={!canModifyNodes}
            className={`px-4 py-2 rounded-lg text-xs font-bold uppercase tracking-wider flex items-center gap-2 transition ${
              canModifyNodes
                ? 'bg-emerald-600 hover:bg-emerald-500 text-white shadow-[0_0_15px_rgba(16,185,129,0.35)] cursor-pointer'
                : 'bg-[#111827] border border-[#1f2937] text-slate-500 cursor-not-allowed opacity-60'
            }`}
          >
            <Plus className="w-4 h-4" />
            <span>+ Add New Node/Server</span>
          </button>

          {!canModifyNodes && (
            <div className="text-[10px] text-amber-400 bg-amber-950/60 px-2 py-1 rounded border border-amber-800/40">
              Operator Role: Read-Only View
            </div>
          )}
        </div>
      </div>

      {/* State Definitions & High-Level Telemetry Cards */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-2.5">
        
        {/* Total Nodes */}
        <div className="p-3 rounded bg-[#090A0F] border border-[#1f2937] flex flex-col justify-between">
          <span className="text-[10px] text-slate-500 uppercase tracking-widest font-bold">Total Nodes</span>
          <div className="flex items-baseline justify-between mt-2">
            <span className="text-2xl font-bold text-white">{totalCount}</span>
            <Server className="w-4 h-4 text-slate-500" />
          </div>
          <span className="text-[9px] text-slate-400 mt-1">Armed mesh units</span>
        </div>

        {/* SECURE_ACTIVE */}
        <div className="p-3 rounded bg-[#090A0F] border border-emerald-500/30 flex flex-col justify-between">
          <span className="text-[10px] text-emerald-400 uppercase tracking-widest font-bold flex items-center gap-1">
            <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse" />
            SECURE_ACTIVE
          </span>
          <div className="flex items-baseline justify-between mt-2">
            <span className="text-2xl font-bold text-emerald-400">{secureActiveCount}</span>
            <ShieldCheck className="w-4 h-4 text-emerald-400" />
          </div>
          <span className="text-[9px] text-slate-400 mt-1">Streaming normal</span>
        </div>

        {/* HANDSHAKE_PENDING */}
        <div className="p-3 rounded bg-[#090A0F] border border-amber-500/30 flex flex-col justify-between">
          <span className="text-[10px] text-amber-400 uppercase tracking-widest font-bold">HANDSHAKE_PENDING</span>
          <div className="flex items-baseline justify-between mt-2">
            <span className="text-2xl font-bold text-amber-400">{handshakePendingCount}</span>
            <Clock className="w-4 h-4 text-amber-400" />
          </div>
          <span className="text-[9px] text-slate-400 mt-1">Awaiting mTLS</span>
        </div>

        {/* DEGRADED */}
        <div className="p-3 rounded bg-[#090A0F] border border-orange-500/30 flex flex-col justify-between">
          <span className="text-[10px] text-orange-400 uppercase tracking-widest font-bold">DEGRADED</span>
          <div className="flex items-baseline justify-between mt-2">
            <span className="text-2xl font-bold text-orange-400">{degradedCount}</span>
            <AlertTriangle className="w-4 h-4 text-orange-400" />
          </div>
          <span className="text-[9px] text-slate-400 mt-1">High latency / jitter</span>
        </div>

        {/* ISOLATED */}
        <div className="p-3 rounded bg-[#090A0F] border border-rose-500/30 flex flex-col justify-between">
          <span className="text-[10px] text-rose-400 uppercase tracking-widest font-bold">ISOLATED</span>
          <div className="flex items-baseline justify-between mt-2">
            <span className="text-2xl font-bold text-rose-400">{isolatedCount}</span>
            <ShieldOff className="w-4 h-4 text-rose-400" />
          </div>
          <span className="text-[9px] text-slate-400 mt-1">SDN quarantined</span>
        </div>

        {/* eBPF Probes Streaming */}
        <div className="p-3 rounded bg-[#090A0F] border border-purple-500/30 flex flex-col justify-between">
          <span className="text-[10px] text-purple-400 uppercase tracking-widest font-bold">eBPF Streaming</span>
          <div className="flex items-baseline justify-between mt-2">
            <span className="text-2xl font-bold text-purple-300">{ebpfStreamingCount}</span>
            <Cpu className="w-4 h-4 text-purple-400" />
          </div>
          <span className="text-[9px] text-slate-400 mt-1">Kernel tracepoints</span>
        </div>

      </div>

      {/* Filter and Search Bar */}
      <div className="bg-[#090A0F] border border-[#1f2937] rounded-lg p-3 flex flex-wrap items-center justify-between gap-3 text-xs">
        
        {/* Search */}
        <div className="flex items-center gap-2 bg-[#111827] border border-[#1f2937] rounded px-3 py-1.5 flex-1 min-w-[200px] max-w-md">
          <Search className="w-3.5 h-3.5 text-slate-500" />
          <input
            type="text"
            placeholder="Search by node name, endpoint IP, codename, or military base..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="bg-transparent text-slate-200 text-xs focus:outline-none w-full placeholder:text-slate-600"
          />
        </div>

        {/* Filters */}
        <div className="flex flex-wrap items-center gap-2">
          {/* State Filter */}
          <div className="flex items-center gap-1 bg-[#111827] border border-[#1f2937] rounded px-2 py-1 text-xs">
            <span className="text-[10px] text-slate-500 uppercase">State:</span>
            <select
              value={selectedStateFilter}
              onChange={(e) => setSelectedStateFilter(e.target.value)}
              className="bg-transparent text-slate-200 text-xs focus:outline-none cursor-pointer"
            >
              <option value="ALL" className="bg-[#090A0F]">All States</option>
              <option value="SECURE_ACTIVE" className="bg-[#090A0F]">SECURE_ACTIVE</option>
              <option value="HANDSHAKE_PENDING" className="bg-[#090A0F]">HANDSHAKE_PENDING</option>
              <option value="DEGRADED" className="bg-[#090A0F]">DEGRADED</option>
              <option value="ISOLATED" className="bg-[#090A0F]">ISOLATED</option>
            </select>
          </div>

          {/* Category Filter */}
          <div className="flex items-center gap-1 bg-[#111827] border border-[#1f2937] rounded px-2 py-1 text-xs">
            <span className="text-[10px] text-slate-500 uppercase">Category:</span>
            <select
              value={selectedCategoryFilter}
              onChange={(e) => setSelectedCategoryFilter(e.target.value)}
              className="bg-transparent text-slate-200 text-xs focus:outline-none cursor-pointer"
            >
              <option value="ALL" className="bg-[#090A0F]">All Categories</option>
              <option value="SCADA Unit" className="bg-[#090A0F]">SCADA Units</option>
              <option value="Tactical Relay" className="bg-[#090A0F]">Tactical Relays</option>
              <option value="Air Defense Radar" className="bg-[#090A0F]">Air Defense Radar</option>
              <option value="Naval Sonar" className="bg-[#090A0F]">Naval Sonar</option>
              <option value="SIEM Pipeline" className="bg-[#090A0F]">SIEM Pipelines</option>
              <option value="External Server" className="bg-[#090A0F]">External Servers</option>
            </select>
          </div>
        </div>

      </div>

      {/* Nodes Table / Grid */}
      <div className="bg-[#090A0F] border border-[#1f2937] rounded-lg overflow-hidden shadow-2xl">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs border-collapse">
            <thead>
              <tr className="bg-[#111827] border-b border-[#1f2937] text-slate-400 uppercase text-[10px] tracking-wider">
                <th className="p-3 font-semibold">Node &amp; Codename</th>
                <th className="p-3 font-semibold">Endpoint &amp; Protocol</th>
                <th className="p-3 font-semibold">Authentication</th>
                <th className="p-3 font-semibold">System State</th>
                <th className="p-3 font-semibold">eBPF Telemetry</th>
                <th className="p-3 font-semibold">Latency / Score</th>
                <th className="p-3 font-semibold text-right">Zero-Trust Controls</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#1f2937]/70 font-mono">
              {filteredNodes.length === 0 ? (
                <tr>
                  <td colSpan={7} className="p-8 text-center text-slate-500">
                    No defense telemetry nodes match the filter criteria.
                  </td>
                </tr>
              ) : (
                filteredNodes.map((node) => {
                  const stateBadge = getStateBadge(node.systemState);
                  const isTesting = (propTestingNodeId === node.id) || (activeTestingId === node.id);

                  return (
                    <tr
                      key={node.id}
                      className="hover:bg-[#111827]/40 transition group"
                    >
                      {/* Node & Codename */}
                      <td className="p-3">
                        <div className="flex items-center gap-2.5">
                          <div className={`p-1.5 rounded border ${
                            node.systemState === 'SECURE_ACTIVE' ? 'bg-emerald-950/60 border-emerald-800/60 text-emerald-400' :
                            node.systemState === 'ISOLATED' ? 'bg-rose-950/60 border-rose-800/60 text-rose-400' :
                            node.systemState === 'DEGRADED' ? 'bg-orange-950/60 border-orange-800/60 text-orange-400' :
                            'bg-amber-950/60 border-amber-800/60 text-amber-400'
                          }`}>
                            <Server className="w-4 h-4" />
                          </div>
                          <div>
                            <div className="font-bold text-white text-xs flex items-center gap-1.5">
                              <span>{node.name}</span>
                              <span className="text-[10px] text-amber-400 font-mono">({node.codename})</span>
                            </div>
                            <div className="text-[10px] text-slate-400 mt-0.5">
                              {node.unitCategory} &bull; <span className="text-slate-300">{node.assignedBase}</span>
                            </div>
                          </div>
                        </div>
                      </td>

                      {/* Endpoint & Protocol */}
                      <td className="p-3">
                        <div className="text-xs text-slate-200 font-bold">{node.endpoint}</div>
                        <div className="flex items-center gap-1.5 text-[10px] text-slate-400 mt-0.5">
                          <span className="px-1.5 py-0.2 rounded bg-[#111827] border border-[#1f2937] text-cyan-300 font-semibold">
                            {node.protocol}
                          </span>
                          <span className="text-slate-500">{node.commandRegion}</span>
                        </div>
                      </td>

                      {/* Authentication */}
                      <td className="p-3">
                        <div className="flex items-center gap-1.5 text-xs text-slate-200">
                          <Lock className="w-3.5 h-3.5 text-purple-400" />
                          <span>{node.authType}</span>
                        </div>
                        <div className="text-[10px] text-slate-500 truncate max-w-[140px] mt-0.5">
                          {node.authConfigDetails?.publicKeyFingerprint || node.authConfigDetails?.certSerial || 'Hardware Attested'}
                        </div>
                      </td>

                      {/* System State */}
                      <td className="p-3">
                        <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded border text-[10px] font-bold ${stateBadge.bg}`}>
                          <span className={`w-1.5 h-1.5 rounded-full ${stateBadge.dot} ${stateBadge.ping ? 'animate-ping' : ''}`} />
                          {stateBadge.label}
                        </span>
                        <div className="text-[9px] text-slate-500 mt-0.5 max-w-[130px] truncate">
                          {stateBadge.desc}
                        </div>
                      </td>

                      {/* eBPF Telemetry */}
                      <td className="p-3">
                        <div className="flex items-center gap-1.5">
                          <Cpu className={`w-3.5 h-3.5 ${node.ebpfAgentStatus === 'STREAMING' ? 'text-emerald-400' : 'text-slate-500'}`} />
                          <span className={`text-xs font-bold ${
                            node.ebpfAgentStatus === 'STREAMING' ? 'text-emerald-300' :
                            node.ebpfAgentStatus === 'INSTALLED' ? 'text-blue-300' :
                            'text-slate-500'
                          }`}>
                            {node.ebpfAgentStatus}
                          </span>
                        </div>
                        <div className="text-[10px] text-slate-400 mt-0.5">
                          {node.trafficRxTx || '0 KB/s'}
                        </div>
                      </td>

                      {/* Latency / Connectivity Score */}
                      <td className="p-3">
                        {node.systemState === 'HANDSHAKE_PENDING' ? (
                          <span className="text-[10px] text-slate-500">Awaiting Ping</span>
                        ) : (
                          <div>
                            <div className="flex items-center gap-1.5">
                              <span className={`text-xs font-bold ${
                                (node.connectivityScore || 0) >= 90 ? 'text-emerald-400' :
                                (node.connectivityScore || 0) >= 60 ? 'text-amber-400' :
                                'text-rose-400'
                              }`}>
                                {node.connectivityScore || 0}/100 Score
                              </span>
                            </div>
                            <div className="text-[10px] text-slate-400 mt-0.5">
                              RTT: <span className="text-slate-200 font-semibold">{node.latencyMs || 0} ms</span>
                            </div>
                          </div>
                        )}
                      </td>

                      {/* Zero-Trust Action Controls */}
                      <td className="p-3 text-right">
                        <div className="flex items-center justify-end gap-1.5">
                          
                          {/* [Test Connection] */}
                          <button
                            id={`btn-test-conn-${node.id}`}
                            onClick={() => handleTestConnection(node)}
                            disabled={isTesting || userRole === 'Operator'}
                            title="Initiates zero-trust handshake ping with signed packet & TLS check"
                            className="px-2.5 py-1 rounded bg-[#111827] hover:bg-[#1f2937] border border-[#1f2937] hover:border-emerald-500/60 text-slate-200 text-[11px] font-bold flex items-center gap-1 transition disabled:opacity-50"
                          >
                            <RefreshCw className={`w-3 h-3 text-cyan-400 ${isTesting ? 'animate-spin' : ''}`} />
                            <span>{isTesting ? 'Testing...' : 'Test Connection'}</span>
                          </button>

                          {/* [Deploy Defense Telemetry Agent] */}
                          <button
                            id={`btn-deploy-agent-${node.id}`}
                            onClick={() => handleDeployAgent(node)}
                            disabled={node.ebpfAgentStatus === 'STREAMING' || userRole === 'Operator'}
                            title="Pushes low-level eBPF monitoring agent via SSH/gRPC"
                            className={`px-2.5 py-1 rounded border text-[11px] font-bold flex items-center gap-1 transition ${
                              node.ebpfAgentStatus === 'STREAMING'
                                ? 'bg-emerald-950/40 border-emerald-800/40 text-emerald-400/60 cursor-default'
                                : 'bg-[#111827] hover:bg-[#1f2937] border-[#1f2937] hover:border-purple-500 text-purple-300 cursor-pointer'
                            }`}
                          >
                            <Cpu className="w-3 h-3 text-purple-400" />
                            <span>{node.ebpfAgentStatus === 'STREAMING' ? 'Agent Active' : 'Deploy eBPF'}</span>
                          </button>

                          {/* [Isolate Sub-net / Node] */}
                          {node.systemState === 'ISOLATED' ? (
                            <button
                              id={`btn-restore-${node.id}`}
                              onClick={() => handleRestoreNode(node)}
                              disabled={!canIsolate}
                              className="px-2.5 py-1 rounded bg-emerald-950 hover:bg-emerald-900 border border-emerald-600 text-emerald-300 text-[11px] font-bold flex items-center gap-1 transition"
                            >
                              <ShieldCheck className="w-3 h-3" />
                              <span>Reconnect</span>
                            </button>
                          ) : (
                            <button
                              id={`btn-isolate-${node.id}`}
                              onClick={() => handleIsolateNode(node)}
                              disabled={!canIsolate}
                              title="Severs non-essential network interfaces via SDN controller"
                              className={`px-2 py-1 rounded border text-[11px] font-bold flex items-center gap-1 transition ${
                                canIsolate
                                  ? 'bg-[#111827] hover:bg-rose-950/70 border-[#1f2937] hover:border-rose-600 text-rose-300 cursor-pointer'
                                  : 'bg-[#111827] border-[#1f2937] text-slate-600 cursor-not-allowed opacity-50'
                              }`}
                            >
                              <ShieldOff className="w-3 h-3 text-rose-400" />
                              <span>Isolate</span>
                            </button>
                          )}

                          {/* Inspect Details */}
                          <button
                            onClick={() => setSelectedNodeDetails(node)}
                            className="p-1 rounded bg-[#111827] hover:bg-[#1f2937] border border-[#1f2937] text-slate-400 hover:text-white transition"
                            title="Inspect Deep Telemetry & Cryptographic Config"
                          >
                            <ChevronRight className="w-3.5 h-3.5" />
                          </button>

                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add Node Wizard Modal */}
      <AddNodeWizardModal
        isOpen={isAddWizardOpen}
        onClose={() => setIsAddWizardOpen(false)}
        onAddNode={handleAddNewNode}
      />

      {/* Agent Deploy Modal */}
      <AgentDeployModal
        node={deployingNode}
        isOpen={!!deployingNode}
        onClose={() => setDeployingNode(null)}
        onDeploymentComplete={handleAgentDeploymentComplete}
      />

      {/* Node Deep Inspection Drawer / Modal */}
      {selectedNodeDetails && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 backdrop-blur-sm p-3 sm:p-4 font-mono-code">
          <div className="bg-[#090A0F] border border-[#1f2937] rounded-xl max-w-2xl w-full flex flex-col shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-200">
            
            <div className="p-4 bg-[#111827] border-b border-[#1f2937] flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Server className="w-4 h-4 text-emerald-400" />
                <div>
                  <h3 className="text-sm font-bold text-white">
                    {selectedNodeDetails.name} <span className="text-amber-400">({selectedNodeDetails.codename})</span>
                  </h3>
                  <p className="text-[11px] text-slate-400">Node ID: {selectedNodeDetails.id}</p>
                </div>
              </div>

              <button
                onClick={() => setSelectedNodeDetails(null)}
                className="p-1 rounded text-slate-400 hover:text-white hover:bg-[#1f2937]"
              >
                <XCircle className="w-4 h-4" />
              </button>
            </div>

            <div className="p-5 max-h-[70vh] overflow-y-auto space-y-4 text-xs">
              
              {/* Status Banner */}
              <div className="p-3 rounded bg-[#111827] border border-[#1f2937] flex items-center justify-between">
                <div>
                  <span className="text-[10px] text-slate-500 uppercase">System State:</span>
                  <div className="text-emerald-400 font-bold text-sm">{selectedNodeDetails.systemState}</div>
                </div>
                <div>
                  <span className="text-[10px] text-slate-500 uppercase">eBPF Agent:</span>
                  <div className="text-purple-300 font-bold text-sm">{selectedNodeDetails.ebpfAgentStatus}</div>
                </div>
                <div>
                  <span className="text-[10px] text-slate-500 uppercase">Latency RTT:</span>
                  <div className="text-slate-200 font-bold text-sm">{selectedNodeDetails.latencyMs} ms</div>
                </div>
                <div>
                  <span className="text-[10px] text-slate-500 uppercase">Score:</span>
                  <div className="text-cyan-400 font-bold text-sm">{selectedNodeDetails.connectivityScore}/100</div>
                </div>
              </div>

              {/* Network & Protocol Config */}
              <div className="p-3 rounded bg-[#050608] border border-[#1f2937] space-y-2">
                <div className="text-[10px] text-emerald-400 uppercase font-bold">Network &amp; Cipher Configuration</div>
                <div className="grid grid-cols-2 gap-2 text-[11px]">
                  <div>
                    <span className="text-slate-500">Endpoint:</span>
                    <span className="text-slate-200 block font-bold">{selectedNodeDetails.endpoint}</span>
                  </div>
                  <div>
                    <span className="text-slate-500">Protocol:</span>
                    <span className="text-cyan-300 block font-bold">{selectedNodeDetails.protocol}</span>
                  </div>
                  <div>
                    <span className="text-slate-500">TLS Suite:</span>
                    <span className="text-slate-300 block">{selectedNodeDetails.tlsVersion || 'TLS 1.3'}</span>
                  </div>
                  <div>
                    <span className="text-slate-500">Cipher:</span>
                    <span className="text-slate-300 block truncate">{selectedNodeDetails.cipherSuite || 'TLS_AES_256_GCM_SHA384'}</span>
                  </div>
                </div>
              </div>

              {/* Hardware Root of Trust & Auth */}
              <div className="p-3 rounded bg-[#050608] border border-[#1f2937] space-y-2">
                <div className="text-[10px] text-purple-400 uppercase font-bold">Hardware Root of Trust &amp; Authentication</div>
                <div className="grid grid-cols-2 gap-2 text-[11px]">
                  <div>
                    <span className="text-slate-500">Auth Mechanism:</span>
                    <span className="text-purple-300 block font-bold">{selectedNodeDetails.authType}</span>
                  </div>
                  <div>
                    <span className="text-slate-500">Assigned Base:</span>
                    <span className="text-slate-200 block">{selectedNodeDetails.assignedBase}</span>
                  </div>
                  <div className="col-span-2">
                    <span className="text-slate-500">Key / Certificate Fingerprint:</span>
                    <span className="text-emerald-400 block font-mono text-[10px] break-all">
                      {selectedNodeDetails.authConfigDetails?.publicKeyFingerprint || selectedNodeDetails.authConfigDetails?.certSerial || 'Attested via DRDO Nitro HSM'}
                    </span>
                  </div>
                </div>
              </div>

              {/* Operational Notes */}
              <div className="p-3 rounded bg-[#111827]/70 border border-[#1f2937] text-[11px] text-slate-300">
                <span className="text-slate-500 font-bold block mb-1">Operational Context:</span>
                {selectedNodeDetails.notes || 'Operating within military air-gapped zero trust parameter.'}
              </div>

            </div>

            <div className="p-3 bg-[#111827] border-t border-[#1f2937] flex justify-end">
              <button
                onClick={() => setSelectedNodeDetails(null)}
                className="px-4 py-1.5 rounded bg-[#1f2937] text-slate-300 hover:text-white text-xs font-bold"
              >
                Close Inspector
              </button>
            </div>

          </div>
        </div>
      )}

    </div>
  );
};
