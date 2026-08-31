import React, { useState } from 'react';
import { TargetNode, ConnectionProtocol, AuthConfigType, NodeSystemState } from '../types';
import {
  X,
  Server,
  Network,
  Lock,
  KeyRound,
  FileCode,
  CheckCircle2,
  AlertTriangle,
  Copy,
  Check,
  ChevronRight,
  ChevronLeft,
  Terminal,
  Shield,
  Upload,
  Cpu
} from 'lucide-react';

interface AddNodeWizardModalProps {
  isOpen: boolean;
  onClose: () => void;
  onAddNode: (newNode: TargetNode) => void;
}

export const AddNodeWizardModal: React.FC<AddNodeWizardModalProps> = ({
  isOpen,
  onClose,
  onAddNode
}) => {
  const [step, setStep] = useState<1 | 2 | 3 | 4>(1);
  const [copied, setCopied] = useState(false);

  // Form Fields
  const [nodeName, setNodeName] = useState('');
  const [codename, setCodename] = useState('');
  const [endpoint, setEndpoint] = useState('');
  const [unitCategory, setUnitCategory] = useState<TargetNode['unitCategory']>('SCADA Unit');
  const [commandRegion, setCommandRegion] = useState<TargetNode['commandRegion']>('Northern Command');
  const [assignedBase, setAssignedBase] = useState('');
  const [protocol, setProtocol] = useState<ConnectionProtocol>('gRPC');
  const [authType, setAuthType] = useState<AuthConfigType>('mTLS Certificate');
  
  // Auth details
  const [certFileUploaded, setCertFileUploaded] = useState(false);
  const [certText, setCertText] = useState('-----BEGIN CERTIFICATE-----\nMIIDXTCCAkWgAwIBAgIU...\n-----END CERTIFICATE-----');
  const [apiToken, setApiToken] = useState('vajra-sec-tok-' + Math.random().toString(36).substring(2, 10));
  const [hsmKey, setHsmKey] = useState('ED25519-HSM-SLOT-01-PUBKEY-99F');

  if (!isOpen) return null;

  const generatedNodeId = `NODE-IND-${unitCategory.toUpperCase().replace(/\s+/g, '-')}-${Math.floor(10 + Math.random() * 90)}`;

  const handleNext = () => {
    if (step < 4) {
      setStep((prev) => (prev + 1) as any);
    }
  };

  const handlePrev = () => {
    if (step > 1) {
      setStep((prev) => (prev - 1) as any);
    }
  };

  const getDeploymentScript = () => {
    return `#!/usr/bin/env bash
# ==============================================================================
# VAJRA-SHIELD v3.0 | SECURE DEFENSE TELEMETRY AGENT ONBOARDING SCRIPT
# Node ID: ${generatedNodeId}
# Endpoint: ${endpoint || '10.240.x.x'} | Protocol: ${protocol}
# ==============================================================================
set -euo pipefail

echo "[+] Initializing Vajra-Shield eBPF agent deployment on $(hostname)..."
curl -sSL https://vajra-shield.mil.in/agent/install.sh | bash -s -- \\
  --node-id "${generatedNodeId}" \\
  --endpoint "${endpoint || '10.240.x.x'}" \\
  --protocol "${protocol}" \\
  --auth-mode "${authType}" \\
  --kernel-probe "ebpf-trace-syscalls"

echo "[+] Registering mTLS cryptographic identity with Vajra Command Mesh..."
systemctl enable --now vajra-shield-agent.service
echo "[✓] Defense Node ${generatedNodeId} successfully integrated into telemetry mesh."`;
  };

  const handleCopyScript = () => {
    navigator.clipboard.writeText(getDeploymentScript());
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const handleFinalSubmit = () => {
    const newNode: TargetNode = {
      id: generatedNodeId,
      name: nodeName.trim() || `${unitCategory} Unit (${endpoint})`,
      codename: codename.trim().toUpperCase() || `NODE-TACTICAL-${Math.floor(100 + Math.random() * 900)}`,
      endpoint: endpoint.trim() || '10.240.18.90',
      protocol,
      authType,
      systemState: 'HANDSHAKE_PENDING',
      unitCategory,
      assignedBase: assignedBase.trim() || 'Forward Defense Garrison',
      commandRegion,
      tlsVersion: 'Awaiting Handshake',
      latencyMs: 0,
      connectivityScore: 0,
      ebpfAgentStatus: 'NOT_INSTALLED',
      lastTelemetryHeartbeat: 'Awaiting Handshake',
      trafficRxTx: '0 KB/s',
      sysCallFilterRulesCount: 0,
      authConfigDetails: {
        certSerial: authType === 'mTLS Certificate' ? `CERT-${Date.now()}` : undefined,
        tokenExpiry: authType === 'API Token' ? '2027-08-30' : undefined,
        hsmSlotId: authType === 'HSM Public Key' ? 'HSM-SLOT-AUTO-01' : undefined,
        publicKeyFingerprint: `SHA256:${Math.random().toString(36).substring(2, 10)}...`
      },
      deployedAgentVersion: 'None',
      notes: `Registered via Target Connection Wizard on ${new Date().toISOString().substring(0, 10)}.`
    };

    onAddNode(newNode);
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 backdrop-blur-sm p-3 sm:p-4 font-mono-code">
      <div className="bg-[#090A0F] border border-[#1f2937] rounded-xl max-w-2xl w-full flex flex-col shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        
        {/* Modal Header */}
        <div className="p-4 bg-[#111827] border-b border-[#1f2937] flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <div className="p-1.5 rounded bg-emerald-950 border border-emerald-700/60 text-emerald-400">
              <Server className="w-4 h-4" />
            </div>
            <div>
              <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
                Target Node Connection Wizard
              </h3>
              <p className="text-[11px] text-slate-400">
                Register external servers, legacy SCADA units, and SIEM pipelines
              </p>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-1 rounded text-slate-400 hover:text-white hover:bg-[#1f2937] transition"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Step Progress Indicator */}
        <div className="bg-[#0c0e14] px-6 py-3 border-b border-[#1f2937] flex items-center justify-between text-xs">
          {[
            { num: 1, label: 'Endpoint & Identity' },
            { num: 2, label: 'Protocol Selector' },
            { num: 3, label: 'Authentication Config' },
            { num: 4, label: 'Deployment Script' }
          ].map((s) => (
            <div key={s.num} className="flex items-center gap-2">
              <div className={`w-6 h-6 rounded-full flex items-center justify-center text-xs font-bold ${
                step === s.num
                  ? 'bg-emerald-600 text-white shadow-[0_0_10px_rgba(16,185,129,0.4)]'
                  : step > s.num
                  ? 'bg-emerald-950 text-emerald-400 border border-emerald-700'
                  : 'bg-[#1f2937] text-slate-400'
              }`}>
                {step > s.num ? '✓' : s.num}
              </div>
              <span className={`hidden sm:inline text-[11px] font-medium ${
                step === s.num ? 'text-emerald-300 font-bold' : step > s.num ? 'text-slate-300' : 'text-slate-500'
              }`}>
                {s.label}
              </span>
              {s.num < 4 && <span className="text-slate-700 mx-1">›</span>}
            </div>
          ))}
        </div>

        {/* Modal Body: Steps */}
        <div className="p-5 max-h-[65vh] overflow-y-auto space-y-4">
          
          {/* STEP 1: Endpoint & Identity */}
          {step === 1 && (
            <div className="space-y-3.5 text-xs">
              <div className="text-[11px] text-emerald-400 font-bold uppercase tracking-wider flex items-center gap-1.5">
                <Network className="w-3.5 h-3.5" />
                Step 1: Define Target System Endpoint &amp; Command Unit
              </div>

              <div>
                <label className="block text-slate-300 text-[11px] font-semibold mb-1">
                  Target Endpoint (IP Address, Hostname, or Subnet Block) <span className="text-red-400">*</span>
                </label>
                <input
                  type="text"
                  placeholder="e.g. 10.240.18.90 or scada-delhi.mil.in or 10.0.8.0/24"
                  value={endpoint}
                  onChange={(e) => setEndpoint(e.target.value)}
                  className="w-full bg-[#111827] border border-[#1f2937] focus:border-emerald-500 rounded p-2.5 text-slate-200 text-xs focus:outline-none"
                />
                <p className="text-[10px] text-slate-500 mt-1">
                  Accepts single IPv4/IPv6 address, CIDR subnet block, or military domain name.
                </p>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-slate-300 text-[11px] font-semibold mb-1">
                    Node Display Name
                  </label>
                  <input
                    type="text"
                    placeholder="e.g. Strategic Radar Array Sector-4"
                    value={nodeName}
                    onChange={(e) => setNodeName(e.target.value)}
                    className="w-full bg-[#111827] border border-[#1f2937] focus:border-emerald-500 rounded p-2 text-slate-200 text-xs focus:outline-none"
                  />
                </div>

                <div>
                  <label className="block text-slate-300 text-[11px] font-semibold mb-1">
                    Tactical Codename
                  </label>
                  <input
                    type="text"
                    placeholder="e.g. TRISHUL-RADAR-09"
                    value={codename}
                    onChange={(e) => setCodename(e.target.value)}
                    className="w-full bg-[#111827] border border-[#1f2937] focus:border-emerald-500 rounded p-2 text-slate-200 text-xs focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-slate-300 text-[11px] font-semibold mb-1">
                    Unit Category
                  </label>
                  <select
                    value={unitCategory}
                    onChange={(e) => setUnitCategory(e.target.value as any)}
                    className="w-full bg-[#111827] border border-[#1f2937] focus:border-emerald-500 rounded p-2 text-slate-200 text-xs focus:outline-none"
                  >
                    <option value="SCADA Unit">SCADA Unit (Power / Turbines / Relays)</option>
                    <option value="Tactical Relay">Tactical Relay (C2 Command Link)</option>
                    <option value="Air Defense Radar">Air Defense Radar (Active Sensor)</option>
                    <option value="Naval Sonar">Naval Sonar (Littoral Sensor Cluster)</option>
                    <option value="SIEM Pipeline">SIEM Pipeline (Log Aggregator)</option>
                    <option value="External Server">External Server (Auxiliary Defense Node)</option>
                  </select>
                </div>

                <div>
                  <label className="block text-slate-300 text-[11px] font-semibold mb-1">
                    Command Region
                  </label>
                  <select
                    value={commandRegion}
                    onChange={(e) => setCommandRegion(e.target.value as any)}
                    className="w-full bg-[#111827] border border-[#1f2937] focus:border-emerald-500 rounded p-2 text-slate-200 text-xs focus:outline-none"
                  >
                    <option value="Northern Command">Northern Command (Udhampur / Ladakh)</option>
                    <option value="Western Command">Western Command (Chandimandir / Punjab)</option>
                    <option value="Eastern Command">Eastern Command (Kolkata / Tezpur)</option>
                    <option value="Southern Naval Command">Southern Naval Command (Kochi / Karwar)</option>
                    <option value="Strategic Air Command">Strategic Air Command (HQ New Delhi)</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-slate-300 text-[11px] font-semibold mb-1">
                  Assigned Military Base / Garrison
                </label>
                <input
                  type="text"
                  placeholder="e.g. Air Force Station Ambala / Western Cyber Division"
                  value={assignedBase}
                  onChange={(e) => setAssignedBase(e.target.value)}
                  className="w-full bg-[#111827] border border-[#1f2937] focus:border-emerald-500 rounded p-2 text-slate-200 text-xs focus:outline-none"
                />
              </div>
            </div>
          )}

          {/* STEP 2: Protocol Selector */}
          {step === 2 && (
            <div className="space-y-3.5 text-xs">
              <div className="text-[11px] text-emerald-400 font-bold uppercase tracking-wider flex items-center gap-1.5">
                <Network className="w-3.5 h-3.5" />
                Step 2: Select Communication Protocol
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {[
                  {
                    id: 'gRPC',
                    title: 'gRPC (HTTP/2 Multiplexed)',
                    desc: 'High-speed protobuf binary streams for real-time telemetry and microservices.',
                    badge: 'Recommended for C2'
                  },
                  {
                    id: 'REST (HTTPS)',
                    title: 'REST (HTTPS / TLS 1.3)',
                    desc: 'Standard encrypted web services and SIEM webhook integrations.',
                    badge: 'SIEM & Cloud'
                  },
                  {
                    id: 'Modbus-TCP',
                    title: 'Modbus-TCP (Port 502)',
                    desc: 'Industrial protocol for SCADA relays, power distribution, and physical actuators.',
                    badge: 'Legacy SCADA'
                  },
                  {
                    id: 'IEC 60870-5-104',
                    title: 'IEC 60870-5-104 (Telecontrol)',
                    desc: 'Standard electric power grid and radar array telecontrol data communication.',
                    badge: 'Power Grids & Radar'
                  }
                ].map((p) => (
                  <button
                    key={p.id}
                    onClick={() => setProtocol(p.id as ConnectionProtocol)}
                    className={`p-3 rounded-lg border text-left transition flex flex-col justify-between gap-2 ${
                      protocol === p.id
                        ? 'bg-emerald-950/60 border-emerald-500 ring-1 ring-emerald-500/80 text-white'
                        : 'bg-[#111827] border-[#1f2937] hover:border-slate-600 text-slate-300'
                    }`}
                  >
                    <div>
                      <div className="flex items-center justify-between mb-1">
                        <span className="font-bold text-xs">{p.title}</span>
                        <span className="text-[9px] px-1.5 py-0.5 rounded bg-[#090A0F] text-emerald-400 border border-emerald-900/60">
                          {p.badge}
                        </span>
                      </div>
                      <p className="text-[10px] text-slate-400 leading-relaxed">{p.desc}</p>
                    </div>
                    <div className="flex items-center gap-1.5 text-[10px] font-bold text-emerald-400 pt-1 border-t border-[#1f2937]">
                      <span>{protocol === p.id ? 'SELECTED' : 'SELECT PROTOCOL'}</span>
                    </div>
                  </button>
                ))}
              </div>

              <div className="p-3 rounded bg-[#111827]/70 border border-[#1f2937] text-[11px] text-slate-400">
                <span className="text-emerald-400 font-bold">Zero-Trust Notice:</span> All communications will be wrapped in hardware-attested cryptographic envelopes regardless of protocol.
              </div>
            </div>
          )}

          {/* STEP 3: Authentication Config */}
          {step === 3 && (
            <div className="space-y-3.5 text-xs">
              <div className="text-[11px] text-emerald-400 font-bold uppercase tracking-wider flex items-center gap-1.5">
                <Lock className="w-3.5 h-3.5" />
                Step 3: Cryptographic Authentication Configuration
              </div>

              {/* Selector */}
              <div className="flex gap-2 border-b border-[#1f2937] pb-2.5">
                {[
                  { id: 'mTLS Certificate', label: 'mTLS Certificate Pair' },
                  { id: 'API Token', label: 'API Bearer Token' },
                  { id: 'HSM Public Key', label: 'HSM Public Key (FIPS 140-2)' }
                ].map((a) => (
                  <button
                    key={a.id}
                    onClick={() => setAuthType(a.id as AuthConfigType)}
                    className={`px-3 py-1.5 rounded text-xs font-semibold transition ${
                      authType === a.id
                        ? 'bg-emerald-950 text-emerald-300 border border-emerald-700'
                        : 'bg-[#111827] text-slate-400 hover:text-slate-200'
                    }`}
                  >
                    {a.label}
                  </button>
                ))}
              </div>

              {authType === 'mTLS Certificate' && (
                <div className="space-y-2.5">
                  <div className="p-3 rounded bg-[#111827] border border-dashed border-[#374151] flex flex-col items-center justify-center text-center gap-1.5">
                    <Upload className="w-5 h-5 text-emerald-400" />
                    <span className="text-[11px] font-bold text-slate-200">
                      Upload Military Root CA Client Certificate &amp; Private Key
                    </span>
                    <span className="text-[10px] text-slate-500">
                      Supports .crt, .pem, .p12 certificate bundles (FIPS 140-2 Compliant)
                    </span>
                    <button
                      onClick={() => setCertFileUploaded(true)}
                      className="mt-1 px-3 py-1 rounded bg-[#1f2937] text-xs text-emerald-400 hover:bg-[#374151] transition"
                    >
                      {certFileUploaded ? '✓ Certificate Bundle Loaded' : 'Browse Files'}
                    </button>
                  </div>

                  <div>
                    <label className="block text-slate-400 text-[10px] font-semibold mb-1">
                      PEM Certificate Content
                    </label>
                    <textarea
                      rows={3}
                      value={certText}
                      onChange={(e) => setCertText(e.target.value)}
                      className="w-full bg-[#050608] border border-[#1f2937] rounded p-2 text-[10px] font-mono text-slate-300 focus:outline-none focus:border-emerald-500"
                    />
                  </div>
                </div>
              )}

              {authType === 'API Token' && (
                <div className="space-y-2.5">
                  <label className="block text-slate-300 text-[11px] font-semibold">
                    Pre-Shared Defense HMAC API Token
                  </label>
                  <input
                    type="text"
                    value={apiToken}
                    onChange={(e) => setApiToken(e.target.value)}
                    className="w-full bg-[#111827] border border-[#1f2937] rounded p-2 text-xs font-mono text-emerald-400 focus:outline-none focus:border-emerald-500"
                  />
                  <p className="text-[10px] text-slate-500">
                    Auto-rotated dynamically every 24 hours via HashiCorp Vault secrets engine.
                  </p>
                </div>
              )}

              {authType === 'HSM Public Key' && (
                <div className="space-y-2.5">
                  <label className="block text-slate-300 text-[11px] font-semibold">
                    Hardware Security Module (HSM) Ed25519 Public Key Fingerprint
                  </label>
                  <input
                    type="text"
                    value={hsmKey}
                    onChange={(e) => setHsmKey(e.target.value)}
                    className="w-full bg-[#111827] border border-[#1f2937] rounded p-2 text-xs font-mono text-purple-300 focus:outline-none focus:border-emerald-500"
                  />
                  <p className="text-[10px] text-slate-500">
                    Attested via nitro enclave hardware root of trust.
                  </p>
                </div>
              )}

            </div>
          )}

          {/* STEP 4: Review & Deployment Script */}
          {step === 4 && (
            <div className="space-y-3.5 text-xs">
              <div className="text-[11px] text-emerald-400 font-bold uppercase tracking-wider flex items-center gap-1.5">
                <Terminal className="w-3.5 h-3.5" />
                Step 4: Review Node Registration &amp; Deployment Script
              </div>

              {/* Summary Card */}
              <div className="p-3 rounded bg-[#111827] border border-[#1f2937] grid grid-cols-2 gap-2 text-[11px]">
                <div>
                  <span className="text-slate-500">Generated Node ID:</span>
                  <span className="text-emerald-400 font-bold block">{generatedNodeId}</span>
                </div>
                <div>
                  <span className="text-slate-500">Target Endpoint:</span>
                  <span className="text-slate-200 font-bold block">{endpoint || '10.240.18.90'}</span>
                </div>
                <div>
                  <span className="text-slate-500">Protocol:</span>
                  <span className="text-amber-400 font-bold block">{protocol}</span>
                </div>
                <div>
                  <span className="text-slate-500">Auth Method:</span>
                  <span className="text-purple-300 font-bold block">{authType}</span>
                </div>
                <div>
                  <span className="text-slate-500">Command Region:</span>
                  <span className="text-slate-300 block">{commandRegion}</span>
                </div>
                <div>
                  <span className="text-slate-500">Initial State:</span>
                  <span className="text-amber-400 font-bold block">HANDSHAKE_PENDING</span>
                </div>
              </div>

              {/* Ready-to-run Script */}
              <div>
                <div className="flex items-center justify-between mb-1">
                  <span className="text-slate-400 text-[10px] uppercase font-bold">
                    Automated Onboarding &amp; eBPF Telemetry Agent Deployment Script
                  </span>
                  <button
                    onClick={handleCopyScript}
                    className="flex items-center gap-1 text-[10px] text-emerald-400 hover:text-emerald-300"
                  >
                    {copied ? <Check className="w-3 h-3 text-emerald-400" /> : <Copy className="w-3 h-3" />}
                    <span>{copied ? 'COPIED TO CLIPBOARD' : 'COPY SCRIPT'}</span>
                  </button>
                </div>

                <div className="p-3 rounded bg-[#050608] border border-[#1f2937] font-mono text-[10px] text-slate-300 max-h-36 overflow-y-auto whitespace-pre">
                  {getDeploymentScript()}
                </div>
              </div>
            </div>
          )}

        </div>

        {/* Modal Footer Controls */}
        <div className="p-4 bg-[#111827] border-t border-[#1f2937] flex items-center justify-between">
          {step > 1 ? (
            <button
              onClick={handlePrev}
              className="px-3.5 py-1.5 rounded bg-[#1f2937] hover:bg-[#374151] text-slate-300 text-xs font-bold flex items-center gap-1 transition"
            >
              <ChevronLeft className="w-3.5 h-3.5" />
              <span>Previous</span>
            </button>
          ) : (
            <div />
          )}

          {step < 4 ? (
            <button
              onClick={handleNext}
              className="px-4 py-1.5 rounded bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-bold flex items-center gap-1.5 transition shadow-[0_0_10px_rgba(16,185,129,0.3)]"
            >
              <span>Next Step</span>
              <ChevronRight className="w-3.5 h-3.5" />
            </button>
          ) : (
            <button
              onClick={handleFinalSubmit}
              className="px-5 py-1.5 rounded bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-bold flex items-center gap-1.5 transition shadow-[0_0_15px_rgba(16,185,129,0.4)]"
            >
              <CheckCircle2 className="w-4 h-4" />
              <span>Register Node &amp; Prepare Agent</span>
            </button>
          )}
        </div>

      </div>
    </div>
  );
};
