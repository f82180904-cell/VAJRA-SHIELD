import React, { useState } from 'react';
import { PlaybookActionType, PlaybookExecutionResult } from '../types';
import {
  Zap,
  Network,
  ShieldAlert,
  KeyRound,
  Terminal,
  Loader2,
  CheckCircle2,
  Play,
  RotateCw,
  Server
} from 'lucide-react';

interface PlaybookBarProps {
  onExecutePlaybook: (action: PlaybookActionType, target?: string) => Promise<PlaybookExecutionResult | null>;
  isExecuting: boolean;
  lastExecution: PlaybookExecutionResult | null;
  highlightedAction?: PlaybookActionType | null;
  userRole?: string;
}

export const PlaybookBar: React.FC<PlaybookBarProps> = ({
  onExecutePlaybook,
  isExecuting,
  lastExecution,
  highlightedAction,
  userRole = 'Commander'
}) => {
  const [activeTabTerminal, setActiveTabTerminal] = useState(false);
  const [targetSubnet, setTargetSubnet] = useState('10.0.4.0/24');
  const canExecute = userRole === 'Commander' || userRole === 'Analyst';

  const handleAction = async (action: PlaybookActionType) => {
    setActiveTabTerminal(true);
    await onExecutePlaybook(action, targetSubnet);
  };

  return (
    <div className="bg-[#0a0c10] border border-[#1f2937] rounded-lg p-3 sm:p-4 flex flex-col gap-3 font-mono-code shadow-xl">
      
      {/* Bar Header */}
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#1f2937] pb-2.5">
        <div className="flex items-center gap-2">
          <div className="p-1.5 rounded bg-[#111827] border border-[#1f2937] text-amber-400">
            <Zap className="w-4 h-4" />
          </div>
          <div>
            <h3 className="text-xs sm:text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
              Automated Incident Response Playbooks
            </h3>
            <p className="text-[10px] text-slate-400">
              Autonomous SOAR execution engines for active Zero-Day mitigation
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 text-[10px]">
          <span className="text-slate-500">Target Subnet:</span>
          <input
            type="text"
            value={targetSubnet}
            onChange={(e) => setTargetSubnet(e.target.value)}
            className="bg-[#111827] border border-[#1f2937] text-slate-200 px-2 py-0.5 rounded text-[10px] w-28 focus:outline-none focus:border-amber-500"
          />
        </div>
      </div>

      {/* Action Buttons Bar */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        
        {/* Playbook 1: Isolate Subnet */}
        <button
          onClick={() => handleAction('isolate_subnet')}
          disabled={isExecuting}
          className={`flex items-center justify-between p-2.5 rounded border text-left transition group ${
            highlightedAction === 'isolate_subnet'
              ? 'bg-amber-950/50 border-amber-500/80 ring-1 ring-amber-500 text-amber-200 animate-pulse'
              : 'bg-[#111827] border-[#1f2937] hover:border-amber-500/60 text-slate-200'
          }`}
        >
          <div className="flex items-center gap-2">
            <Network className="w-4 h-4 text-amber-400 shrink-0" />
            <div>
              <div className="text-xs font-bold uppercase tracking-tight flex items-center gap-1.5">
                <span>[Isolate Subnet]</span>
                {highlightedAction === 'isolate_subnet' && (
                  <span className="text-[9px] px-1 rounded bg-amber-500 text-black font-bold">UEBA RECOMMENDED</span>
                )}
              </div>
              <div className="text-[10px] text-slate-400">Air-gap egress traffic</div>
            </div>
          </div>
          {isExecuting && lastExecution?.action === 'isolate_subnet' ? (
            <Loader2 className="w-4 h-4 animate-spin text-amber-400" />
          ) : (
            <Play className="w-3.5 h-3.5 text-slate-500 group-hover:text-amber-400" />
          )}
        </button>

        {/* Playbook 2: Flush IPTables */}
        <button
          onClick={() => handleAction('flush_iptables')}
          disabled={isExecuting}
          className="flex items-center justify-between p-2.5 rounded bg-[#111827] border border-[#1f2937] hover:border-red-500/60 text-slate-200 text-left transition group"
        >
          <div className="flex items-center gap-2">
            <ShieldAlert className="w-4 h-4 text-red-400 shrink-0" />
            <div>
              <div className="text-xs font-bold uppercase tracking-tight">[Flush IPTables]</div>
              <div className="text-[10px] text-slate-400">Zero-Trust perimeter reset</div>
            </div>
          </div>
          {isExecuting && lastExecution?.action === 'flush_iptables' ? (
            <Loader2 className="w-4 h-4 animate-spin text-red-400" />
          ) : (
            <Play className="w-3.5 h-3.5 text-slate-500 group-hover:text-red-400" />
          )}
        </button>

        {/* Playbook 3: Rotate Service Credentials */}
        <button
          onClick={() => handleAction('rotate_credentials')}
          disabled={isExecuting}
          className="flex items-center justify-between p-2.5 rounded bg-[#111827] border border-[#1f2937] hover:border-emerald-500/60 text-slate-200 text-left transition group"
        >
          <div className="flex items-center gap-2">
            <KeyRound className="w-4 h-4 text-emerald-400 shrink-0" />
            <div>
              <div className="text-xs font-bold uppercase tracking-tight">[Rotate Credentials]</div>
              <div className="text-[10px] text-slate-400">mTLS certs &amp; HMAC keys</div>
            </div>
          </div>
          {isExecuting && lastExecution?.action === 'rotate_credentials' ? (
            <Loader2 className="w-4 h-4 animate-spin text-emerald-400" />
          ) : (
            <Play className="w-3.5 h-3.5 text-slate-500 group-hover:text-emerald-400" />
          )}
        </button>

      </div>

      {/* Embedded Terminal Output if lastExecution exists */}
      {lastExecution && (
        <div className="p-3 rounded bg-[#050608] border border-[#1f2937] text-xs flex flex-col gap-2">
          <div className="flex items-center justify-between border-b border-[#1f2937] pb-1.5 text-[10px]">
            <div className="flex items-center gap-1.5 text-slate-300">
              <Terminal className="w-3.5 h-3.5 text-amber-400" />
              <span className="font-bold">{lastExecution.actionTitle}</span>
              <span className="text-slate-500 font-mono">({lastExecution.ansiblePlaybook})</span>
            </div>
            <div className="flex items-center gap-2">
              <span className="text-emerald-400 bg-emerald-950/60 px-1.5 py-0.5 rounded border border-emerald-800/40 font-bold">
                {lastExecution.status} ({lastExecution.executionTimeMs}ms)
              </span>
              <span className="text-slate-500">{lastExecution.iptablesRulesAppliedCount} rules</span>
            </div>
          </div>

          <div className="space-y-1 font-mono text-[11px] max-h-36 overflow-y-auto pr-1">
            {lastExecution.logs.map((log, i) => (
              <div key={i} className="text-slate-300 flex items-start gap-2">
                <span className="text-slate-600 select-none">&gt;</span>
                <span className={log.includes('COMPLETE') || log.includes('successfully') ? 'text-emerald-300 font-bold' : log.includes('IPTABLES') ? 'text-amber-300' : 'text-slate-300'}>
                  {log}
                </span>
              </div>
            ))}
          </div>

          <div className="pt-1.5 border-t border-[#1f2937] flex items-center justify-between text-[10px] text-slate-500">
            <span className="truncate max-w-xs">Audit Hash: {lastExecution.mitigationConfirmationHash}</span>
            <span>Recorded in Hyperledger Fabric BFT</span>
          </div>
        </div>
      )}

    </div>
  );
};
