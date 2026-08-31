import React from 'react';
import { TargetSystem, ScanResult, Z3VerificationResult, RedTeamSimulationResult, XAIReport, UserRole } from '../types';
import { TARGET_SYSTEMS } from '../data/mockSystems';
import {
  Radar,
  Bug,
  ShieldCheck,
  Cpu,
  BrainCircuit,
  Play,
  RotateCcw,
  CheckCircle2,
  AlertTriangle,
  Loader2,
  Flame,
  TerminalSquare,
  Binary,
  WifiOff,
  Wifi,
  Lock
} from 'lucide-react';

interface LeftControlPanelProps {
  selectedTarget: TargetSystem;
  onSelectTarget: (target: TargetSystem) => void;
  onStartScan: () => void;
  onRunAdversarialSim: () => void;
  onExecuteFormalProof: () => void;
  onGenerateXAIReport: () => void;
  onRunFullAutonomousPipeline: () => void;
  isScanning: boolean;
  isSimulatingRedTeam: boolean;
  isVerifyingZ3: boolean;
  isGeneratingXAI: boolean;
  isFullPipelineRunning: boolean;
  scanResult: ScanResult | null;
  z3Result: Z3VerificationResult | null;
  redTeamResult: RedTeamSimulationResult | null;
  xaiReport: XAIReport | null;
  isLocked: boolean;
  airGapped: boolean;
  userRole: UserRole;
}

export const LeftControlPanel: React.FC<LeftControlPanelProps> = ({
  selectedTarget,
  onSelectTarget,
  onStartScan,
  onRunAdversarialSim,
  onExecuteFormalProof,
  onGenerateXAIReport,
  onRunFullAutonomousPipeline,
  isScanning,
  isSimulatingRedTeam,
  isVerifyingZ3,
  isGeneratingXAI,
  isFullPipelineRunning,
  scanResult,
  z3Result,
  redTeamResult,
  xaiReport,
  isLocked,
  airGapped,
  userRole
}) => {
  // RBAC Privileges:
  // Operator: Read-only access to threat feeds & telemetry
  // Auditor: Audit & verification only
  // Analyst & Commander: Can run scans, verification, simulation
  const canRunActions = userRole === 'Commander' || userRole === 'Analyst';
  const isOperator = userRole === 'Operator';
  const isAuditor = userRole === 'Auditor';
  return (
    <aside className="w-full lg:w-80 xl:w-88 flex flex-col gap-4 bg-[#090A0F] border border-[#1f2937] rounded-lg p-4 shadow-2xl shrink-0 font-mono-code">
      
      {/* Target Infrastructure Selector */}
      <div>
        <div className="flex items-center justify-between mb-2">
          <label className="text-[10px] font-bold text-slate-400 uppercase tracking-widest flex items-center gap-1.5">
            <Radar className="w-3.5 h-3.5 text-emerald-400" />
            Target Infrastructure
          </label>
          <span className="text-[9px] px-1.5 py-0.5 rounded bg-[#111827] text-emerald-400 border border-emerald-900/40">
            MIL-SPEC-810H
          </span>
        </div>

        <select
          id="target-system-select"
          value={selectedTarget.id}
          onChange={(e) => {
            const found = TARGET_SYSTEMS.find((t) => t.id === e.target.value);
            if (found) onSelectTarget(found);
          }}
          disabled={isScanning || isFullPipelineRunning || isLocked}
          className="w-full bg-[#111827] border border-[#1f2937] rounded px-3 py-2 text-xs text-slate-200 focus:outline-none focus:border-emerald-500 transition cursor-pointer"
        >
          {TARGET_SYSTEMS.map((sys) => (
            <option key={sys.id} value={sys.id} className="bg-[#090A0F] text-slate-200">
              {sys.name} ({sys.cveId})
            </option>
          ))}
        </select>

        {/* Selected target metadata badge */}
        <div className="mt-2.5 p-2.5 rounded bg-[#111827]/80 border border-[#1f2937] text-[11px] flex flex-col gap-1.5">
          <div className="flex items-center justify-between text-slate-400">
            <span>Codename:</span>
            <span className="text-amber-400 font-semibold">{selectedTarget.codename}</span>
          </div>
          <div className="flex items-center justify-between text-slate-400">
            <span>Vulnerability:</span>
            <span className="text-red-400 font-semibold">{selectedTarget.cveId} ({selectedTarget.cvssScore} CVSS)</span>
          </div>
          <div className="flex items-center justify-between text-slate-400">
            <span>Language / Env:</span>
            <span className="text-emerald-400">{selectedTarget.language}</span>
          </div>
        </div>
      </div>

      {/* Primary Action Buttons */}
      <div className="flex flex-col gap-2">
        <div className="flex items-center justify-between">
          <div className="text-[10px] text-slate-500 uppercase tracking-widest font-bold">
            Autonomous Engine Actions
          </div>
          <span className="text-[9px] text-slate-500">Async APIs</span>
        </div>

        {!canRunActions && (
          <div className="p-2 rounded bg-amber-950/40 border border-amber-800/40 text-[10px] text-amber-300 flex items-center gap-1.5">
            <Lock className="w-3 h-3 text-amber-400 shrink-0" />
            <span>{isOperator ? 'Operator Role: Read-only telemetry access.' : 'Auditor Role: Ledger query mode only.'}</span>
          </div>
        )}

        {/* Button 1: START FULL SYSTEM SCAN */}
        <button
          id="btn-start-full-scan"
          onClick={onStartScan}
          disabled={!canRunActions || isScanning || isFullPipelineRunning || isLocked}
          className={`w-full text-left bg-[#111827] border border-[#1f2937] hover:border-emerald-500 p-3 rounded group transition-all relative overflow-hidden disabled:opacity-50 disabled:cursor-not-allowed ${
            scanResult ? 'border-emerald-500/50' : ''
          } ${isScanning ? 'ring-1 ring-emerald-500 animate-pulse' : ''}`}
        >
          <div className="flex items-start justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <div className="p-1.5 rounded bg-[#090A0F] border border-[#1f2937] text-emerald-400 group-hover:text-emerald-300">
                {isScanning ? <Loader2 className="w-4 h-4 animate-spin text-emerald-400" /> : <Bug className="w-4 h-4" />}
              </div>
              <div>
                <div className="text-[11px] font-bold text-emerald-400 group-hover:text-emerald-300">
                  START FULL SYSTEM SCAN
                </div>
                <div className="text-[9px] text-slate-500 mt-0.5 uppercase">
                  Semgrep SAST &amp; AFL++ DAST
                </div>
              </div>
            </div>

            {scanResult && !isScanning && (
              <span className="flex items-center gap-1 px-1.5 py-0.5 rounded bg-red-950 text-red-300 border border-red-800 text-[9px] font-bold">
                <AlertTriangle className="w-3 h-3 text-red-400" />
                FOUND
              </span>
            )}
          </div>
        </button>

        {/* Button 2: RUN ADVERSARIAL SIMULATION */}
        <button
          id="btn-run-adversarial-sim"
          onClick={onRunAdversarialSim}
          disabled={!canRunActions || isSimulatingRedTeam || isFullPipelineRunning || isLocked}
          className={`w-full text-left bg-[#111827] border border-[#1f2937] hover:border-amber-500 p-3 rounded group transition-all relative overflow-hidden disabled:opacity-50 disabled:cursor-not-allowed ${
            redTeamResult ? 'border-amber-500/50' : ''
          } ${isSimulatingRedTeam ? 'ring-1 ring-amber-500 animate-pulse' : ''}`}
        >
          <div className="flex items-start justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <div className="p-1.5 rounded bg-[#090A0F] border border-[#1f2937] text-amber-400 group-hover:text-amber-300">
                {isSimulatingRedTeam ? <Loader2 className="w-4 h-4 animate-spin text-amber-400" /> : <Flame className="w-4 h-4" />}
              </div>
              <div>
                <div className="text-[11px] font-bold text-amber-400 group-hover:text-amber-300">
                  RUN ADVERSARIAL SIMULATION
                </div>
                <div className="text-[9px] text-slate-500 mt-0.5 uppercase">
                  50K Fuzzed Red-Team Payloads
                </div>
              </div>
            </div>

            {redTeamResult && !isSimulatingRedTeam && (
              <span className="flex items-center gap-1 px-1.5 py-0.5 rounded bg-emerald-950 text-emerald-300 border border-emerald-800 text-[9px] font-bold">
                <CheckCircle2 className="w-3 h-3 text-emerald-400" />
                BLOCKED
              </span>
            )}
          </div>
        </button>

        {/* Button 3: EXECUTE FORMAL PROOF */}
        <button
          id="btn-execute-formal-proof"
          onClick={onExecuteFormalProof}
          disabled={!canRunActions || isVerifyingZ3 || isFullPipelineRunning || isLocked}
          className={`w-full text-left bg-[#111827] border border-[#1f2937] hover:border-purple-500 p-3 rounded group transition-all relative overflow-hidden disabled:opacity-50 disabled:cursor-not-allowed ${
            z3Result ? 'border-purple-500/50' : ''
          } ${isVerifyingZ3 ? 'ring-1 ring-purple-500 animate-pulse' : ''}`}
        >
          <div className="flex items-start justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <div className="p-1.5 rounded bg-[#090A0F] border border-[#1f2937] text-purple-400 group-hover:text-purple-300">
                {isVerifyingZ3 ? <Loader2 className="w-4 h-4 animate-spin text-purple-400" /> : <Binary className="w-4 h-4" />}
              </div>
              <div>
                <div className="text-[11px] font-bold text-purple-400 group-hover:text-purple-300">
                  EXECUTE FORMAL PROOF
                </div>
                <div className="text-[9px] text-slate-500 mt-0.5 uppercase">
                  Z3 Theorem Prover (4 Invariants)
                </div>
              </div>
            </div>

            {z3Result && !isVerifyingZ3 && (
              <span className="flex items-center gap-1 px-1.5 py-0.5 rounded bg-purple-950 text-purple-300 border border-purple-800 text-[9px] font-bold">
                <CheckCircle2 className="w-3 h-3 text-purple-400" />
                PROVED (UNSAT)
              </span>
            )}
          </div>
        </button>

        {/* Button 4: GENERATE XAI REPORT */}
        <button
          id="btn-generate-xai-report"
          onClick={onGenerateXAIReport}
          disabled={!canRunActions || isGeneratingXAI || isFullPipelineRunning || isLocked}
          className={`w-full text-left bg-[#111827] border border-[#1f2937] hover:border-emerald-500 p-3 rounded group transition-all relative overflow-hidden disabled:opacity-50 disabled:cursor-not-allowed ${
            xaiReport ? 'border-emerald-500/50' : ''
          } ${isGeneratingXAI ? 'ring-1 ring-emerald-500 animate-pulse' : ''}`}
        >
          <div className="flex items-start justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <div className="p-1.5 rounded bg-[#090A0F] border border-[#1f2937] text-emerald-400 group-hover:text-emerald-300">
                {isGeneratingXAI ? <Loader2 className="w-4 h-4 animate-spin text-emerald-400" /> : <BrainCircuit className="w-4 h-4" />}
              </div>
              <div>
                <div className="text-[11px] font-bold text-emerald-400 group-hover:text-emerald-300">
                  GENERATE XAI REPORT
                </div>
                <div className="text-[9px] text-slate-500 mt-0.5 uppercase">
                  {airGapped ? 'Ollama/vLLM Local Defense' : 'Gemini 3.7 Synthesis'}
                </div>
              </div>
            </div>

            {xaiReport && !isGeneratingXAI && (
              <span className="flex items-center gap-1 px-1.5 py-0.5 rounded bg-emerald-950 text-emerald-300 border border-emerald-800 text-[9px] font-bold">
                <CheckCircle2 className="w-3 h-3 text-emerald-400" />
                SYNTHESIZED
              </span>
            )}
          </div>
        </button>
      </div>

      {/* Autonomous Remediation Master Trigger */}
      <div className="pt-2 border-t border-[#1f2937]">
        <button
          id="btn-run-full-autonomous-pipeline"
          onClick={onRunFullAutonomousPipeline}
          disabled={!canRunActions || isFullPipelineRunning || isScanning || isLocked}
          className="w-full py-3 px-3 bg-emerald-600 hover:bg-emerald-500 text-white disabled:opacity-50 disabled:cursor-not-allowed rounded text-xs font-bold tracking-wider uppercase flex items-center justify-center gap-2 shadow-[0_0_15px_rgba(16,185,129,0.3)] transition cursor-pointer"
        >
          {isFullPipelineRunning ? (
            <>
              <Loader2 className="w-4 h-4 animate-spin" />
              <span>AUTONOMOUS LOOP RUNNING...</span>
            </>
          ) : (
            <>
              <Play className="w-4 h-4 fill-current" />
              <span>RUN FULL AUTONOMOUS PIPELINE</span>
            </>
          )}
        </button>
      </div>

      {/* Engine Telemetry Status Mini-Card */}
      <div className="mt-auto p-3 rounded bg-[#111827]/60 border border-[#1f2937] text-[11px]">
        <div className="text-slate-400 flex items-center justify-between mb-1.5">
          <span className="flex items-center gap-1 text-[10px] uppercase font-bold text-slate-400">
            <TerminalSquare className="w-3 h-3 text-emerald-400" />
            Active Defense Engine:
          </span>
          <span className="text-emerald-400 font-bold text-[10px]">ARMED</span>
        </div>
        <div className="grid grid-cols-2 gap-1.5 text-[10px] text-slate-400">
          <div className="bg-[#090A0F] px-2 py-1 rounded border border-[#1f2937]">
            Semgrep SAST: <span className="text-slate-200 font-semibold">v1.42 MISRA</span>
          </div>
          <div className="bg-[#090A0F] px-2 py-1 rounded border border-[#1f2937]">
            AFL++ DAST: <span className="text-slate-200 font-semibold">v4.09c ASan</span>
          </div>
          <div className="bg-[#090A0F] px-2 py-1 rounded border border-[#1f2937]">
            Z3 Prover: <span className="text-slate-200 font-semibold">v4.12 SMT</span>
          </div>
          <div className="bg-[#090A0F] px-2 py-1 rounded border border-[#1f2937]">
            AI Core: <span className="text-emerald-300 font-semibold">{airGapped ? 'Ollama Local' : 'Gemini 3.7'}</span>
          </div>
        </div>
      </div>

    </aside>
  );
};
