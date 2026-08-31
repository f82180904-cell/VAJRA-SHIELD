import React from 'react';
import { UserRole, SystemStatus, ActiveTab } from '../types';
import {
  Shield,
  ShieldAlert,
  ShieldCheck,
  AlertOctagon,
  RefreshCw,
  UserCheck,
  Layers,
  FileCode,
  Presentation,
  Database,
  Terminal,
  Wifi,
  WifiOff,
  Activity,
  Zap,
  Server
} from 'lucide-react';

interface TopBarProps {
  systemStatus: SystemStatus;
  userRole: UserRole;
  onRoleChange: (role: UserRole) => void;
  onEmergencyHaltClick: () => void;
  activeTab: ActiveTab;
  onTabChange: (tab: ActiveTab) => void;
  isLocked: boolean;
  airGapped: boolean;
  onToggleAirGapped: () => void;
  onResetDemo?: () => void;
}

export const TopBar: React.FC<TopBarProps> = ({
  systemStatus,
  userRole,
  onRoleChange,
  onEmergencyHaltClick,
  activeTab,
  onTabChange,
  isLocked,
  airGapped,
  onToggleAirGapped,
  onResetDemo
}) => {
  // Status indicator config
  const getStatusBadge = () => {
    switch (systemStatus) {
      case 'monitoring':
        return {
          bg: 'bg-emerald-950/80 border-emerald-500/40 text-emerald-400',
          dot: 'bg-emerald-400',
          ping: 'bg-emerald-400',
          label: 'MONITORING (NORMAL OPERATIONAL STATE)',
          icon: ShieldCheck
        };
      case 'patching':
        return {
          bg: 'bg-amber-950/80 border-amber-500/40 text-amber-400',
          dot: 'bg-amber-400',
          ping: 'bg-amber-400',
          label: 'PATCHING & FORMAL PROOF IN PROGRESS',
          icon: RefreshCw
        };
      case 'breached':
        return {
          bg: 'bg-rose-950/80 border-rose-500/40 text-rose-400',
          dot: 'bg-rose-500',
          ping: 'bg-rose-500',
          label: 'CRITICAL THREAT DETECTED (CWE-120 RCE)',
          icon: ShieldAlert
        };
      case 'halted':
        return {
          bg: 'bg-red-950/90 border-red-500 text-red-300',
          dot: 'bg-red-500',
          ping: '',
          label: 'AUTOMATION HALTED (AIR-GAP LOCKDOWN)',
          icon: AlertOctagon
        };
      case 'deployed':
        return {
          bg: 'bg-emerald-950/80 border-emerald-500/40 text-emerald-400',
          dot: 'bg-emerald-400',
          ping: 'bg-emerald-400',
          label: 'HOT-SWAPPED & FABRIC LEDGER SEALED',
          icon: Shield
        };
      default:
        return {
          bg: 'bg-[#111827] border-[#1f2937] text-slate-300',
          dot: 'bg-slate-400',
          ping: '',
          label: 'SYSTEM STANDBY',
          icon: Shield
        };
    }
  };

  const statusInfo = getStatusBadge();
  const StatusIcon = statusInfo.icon;

  return (
    <header className="border-b border-[#1f2937] bg-[#090A0F] px-4 sm:px-6 py-2.5 text-[#e0e0e0] select-none sticky top-0 z-30 font-mono-code shadow-2xl">
      <div className="max-w-[1920px] mx-auto flex flex-col lg:flex-row items-center justify-between gap-3">
        
        {/* Left: Branding & Subtitle */}
        <div className="flex items-center gap-3 w-full lg:w-auto justify-between lg:justify-start">
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 bg-emerald-600 border border-emerald-400/50 rounded flex items-center justify-center font-bold text-white shadow-[0_0_15px_rgba(16,185,129,0.4)] shrink-0">
              V
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-xs sm:text-sm tracking-widest uppercase text-slate-300">
                  <span className="text-white font-bold text-emerald-400">VAJRA-SHIELD v3.0</span> <span className="text-slate-600 hidden sm:inline">|</span> <span className="hidden sm:inline text-slate-300 font-semibold">Autonomous Cyber-Defense Platform</span>
                </h1>
              </div>
              <p className="text-[10px] text-slate-400 tracking-tight">
                Indian Armed Forces Zero Trust Defense &bull; DRDO / CERT-IN Mil-Spec
              </p>
            </div>
          </div>

          {/* Mobile Air-Gap Toggle & Status */}
          <div className="flex lg:hidden items-center gap-2">
            <button
              onClick={onToggleAirGapped}
              className={`p-1.5 rounded border text-xs flex items-center gap-1 ${
                airGapped ? 'bg-emerald-950 text-emerald-300 border-emerald-600' : 'bg-[#111827] text-slate-400 border-[#1f2937]'
              }`}
            >
              {airGapped ? <WifiOff className="w-3.5 h-3.5 text-emerald-400" /> : <Wifi className="w-3.5 h-3.5 text-amber-400" />}
            </button>
            <div className={`p-1 rounded ${statusInfo.bg}`}>
              <StatusIcon className="w-4 h-4" />
            </div>
          </div>
        </div>

        {/* Center: Air-Gapped Mode Toggle + System State Telemetry */}
        <div className="hidden sm:flex items-center gap-3">
          
          {/* Air-Gapped Mode Toggle Switch */}
          <div className="flex items-center gap-2 px-3 py-1 rounded bg-[#111827] border border-[#1f2937]">
            <button
              id="air-gapped-toggle-btn"
              onClick={onToggleAirGapped}
              className="flex items-center gap-2 focus:outline-none group cursor-pointer"
              title="Toggle between Air-Gapped Offline Local Mode and Connected Mode"
            >
              <div className={`w-8 h-4 rounded-full transition-colors relative p-0.5 ${
                airGapped ? 'bg-emerald-600' : 'bg-slate-700'
              }`}>
                <div className={`w-3 h-3 rounded-full bg-white transition-transform ${
                  airGapped ? 'translate-x-4' : 'translate-x-0'
                }`} />
              </div>
              <span className="text-xs font-bold text-slate-200 group-hover:text-white flex items-center gap-1.5">
                {airGapped ? (
                  <>
                    <WifiOff className="w-3.5 h-3.5 text-emerald-400" />
                    <span>Air-Gapped Mode</span>
                  </>
                ) : (
                  <>
                    <Wifi className="w-3.5 h-3.5 text-amber-400" />
                    <span>Connected Mode</span>
                  </>
                )}
              </span>
            </button>

            <span className={`text-[9px] font-bold px-1.5 py-0.5 rounded border uppercase ${
              airGapped
                ? 'bg-emerald-950/90 text-emerald-300 border-emerald-700/60'
                : 'bg-amber-950/90 text-amber-300 border-amber-700/60'
            }`}>
              {airGapped ? 'LOCAL OFFLINE ENGINE' : 'HYBRID CLOUD'}
            </span>
          </div>

          {/* System Status Pill */}
          <div className={`hidden md:flex items-center gap-2 px-3 py-1 rounded border text-xs ${statusInfo.bg}`}>
            <span className="relative flex h-2 w-2">
              {statusInfo.ping && (
                <span className={`animate-ping absolute inline-flex h-full w-full rounded-full opacity-75 ${statusInfo.ping}`} />
              )}
              <span className={`relative inline-flex rounded-full h-2 w-2 ${statusInfo.dot}`} />
            </span>
            <StatusIcon className="w-3.5 h-3.5 shrink-0" />
            <span className="font-bold tracking-tight text-[11px]">{statusInfo.label}</span>
          </div>
        </div>

        {/* Right: Role Switcher & Emergency Halt Trigger */}
        <div className="flex items-center gap-2.5 w-full lg:w-auto justify-between lg:justify-end">
          
          {/* Role Switcher */}
          <div className="flex items-center bg-[#111827] border border-[#1f2937] rounded p-0.5 text-xs">
            <span className="text-[10px] text-slate-500 uppercase px-2 hidden xl:inline flex items-center gap-1">
              <UserCheck className="w-3 h-3 text-emerald-400" />
              Role:
            </span>
            {(['Commander', 'Analyst', 'Auditor', 'Operator'] as UserRole[]).map((role) => (
              <button
                key={role}
                onClick={() => onRoleChange(role)}
                className={`px-2.5 py-1 rounded transition text-xs font-semibold ${
                  userRole === role
                    ? 'bg-[#1f2937] text-emerald-300 border border-[#374151]'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                {role}
              </button>
            ))}
          </div>

          {/* Emergency Halt Button */}
          <button
            id="emergency-halt-topbar-btn"
            onClick={onEmergencyHaltClick}
            className={`px-3 py-1.5 rounded text-xs font-bold uppercase tracking-wider flex items-center gap-1.5 transition ${
              isLocked
                ? 'bg-red-950 border border-red-500 text-red-300 cursor-not-allowed'
                : 'bg-red-600 hover:bg-red-500 text-white shadow-[0_0_10px_rgba(239,68,68,0.4)]'
            }`}
          >
            <AlertOctagon className="w-3.5 h-3.5" />
            <span>{isLocked ? 'AIR-GAP LOCKED' : 'CIRCUIT BREAKER'}</span>
          </button>

          {/* Reset Demo */}
          {onResetDemo && (
            <button
              onClick={onResetDemo}
              title="Reset Sandbox State"
              className="p-1.5 rounded bg-[#111827] border border-[#1f2937] text-slate-400 hover:text-slate-200 hover:bg-[#1f2937] transition"
            >
              <RefreshCw className="w-3.5 h-3.5" />
            </button>
          )}

        </div>
      </div>

      {/* Navigation Sub-bar (Tabs) */}
      <div className="max-w-[1920px] mx-auto mt-2 pt-2 border-t border-[#1f2937]/80 flex items-center justify-between overflow-x-auto gap-2 text-xs">
        <div className="flex items-center gap-1.5">
          <button
            onClick={() => onTabChange('console')}
            className={`flex items-center gap-1.5 px-3 py-1 rounded transition ${
              activeTab === 'console'
                ? 'bg-[#111827] text-emerald-400 font-bold border border-[#1f2937]'
                : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Terminal className="w-3.5 h-3.5" />
            <span>Mission Console</span>
          </button>

          <button
            id="tab-btn-node-manager"
            onClick={() => onTabChange('node-manager')}
            className={`flex items-center gap-1.5 px-3 py-1 rounded transition ${
              activeTab === 'node-manager'
                ? 'bg-[#111827] text-emerald-400 font-bold border border-[#1f2937]'
                : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Server className="w-3.5 h-3.5 text-emerald-400" />
            <span>Target Nodes &amp; Mesh</span>
          </button>

          <button
            onClick={() => onTabChange('code-diff')}
            className={`flex items-center gap-1.5 px-3 py-1 rounded transition ${
              activeTab === 'code-diff'
                ? 'bg-[#111827] text-emerald-400 font-bold border border-[#1f2937]'
                : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Layers className="w-3.5 h-3.5" />
            <span>High-Assurance Code Diff</span>
          </button>

          <button
            onClick={() => onTabChange('blockchain-ledger')}
            className={`flex items-center gap-1.5 px-3 py-1 rounded transition ${
              activeTab === 'blockchain-ledger'
                ? 'bg-[#111827] text-emerald-400 font-bold border border-[#1f2937]'
                : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Database className="w-3.5 h-3.5 text-emerald-400" />
            <span>Hyperledger Fabric Ledger</span>
          </button>

          <button
            onClick={() => onTabChange('ueba-matrix')}
            className={`flex items-center gap-1.5 px-3 py-1 rounded transition ${
              activeTab === 'ueba-matrix'
                ? 'bg-[#111827] text-emerald-400 font-bold border border-[#1f2937]'
                : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Activity className="w-3.5 h-3.5 text-purple-400" />
            <span>UEBA Insider Threat Matrix</span>
          </button>

          <button
            onClick={() => onTabChange('fastapi-backend')}
            className={`flex items-center gap-1.5 px-3 py-1 rounded transition ${
              activeTab === 'fastapi-backend'
                ? 'bg-[#111827] text-emerald-400 font-bold border border-[#1f2937]'
                : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <FileCode className="w-3.5 h-3.5" />
            <span>FastAPI Defense Microservice</span>
          </button>

          <button
            onClick={() => onTabChange('presentation-deck')}
            className={`flex items-center gap-1.5 px-3 py-1 rounded transition ${
              activeTab === 'presentation-deck'
                ? 'bg-[#111827] text-emerald-400 font-bold border border-[#1f2937]'
                : 'text-slate-400 hover:text-slate-200'
            }`}
          >
            <Presentation className="w-3.5 h-3.5" />
            <span>Defense Pitch Deck</span>
          </button>
        </div>

        <div className="hidden xl:flex items-center gap-3 text-[11px] text-slate-400">
          <span>CERT-IN-MIL Compliance: <strong className="text-emerald-400">PASSED</strong></span>
          <span>&bull;</span>
          <span>Zero-Trust Policy: <strong className="text-emerald-400">ENFORCED</strong></span>
        </div>
      </div>
    </header>
  );
};
