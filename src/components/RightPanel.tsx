import React from 'react';
import { VerificationChecklist, BlockchainBlock, UserRole } from '../types';
import {
  Gauge,
  CheckCircle2,
  XCircle,
  Database,
  Lock,
  CloudLightning,
  ShieldCheck,
  Award,
  Loader2,
  ExternalLink,
  Fingerprint
} from 'lucide-react';

interface RightPanelProps {
  checklist: VerificationChecklist;
  onToggleCheck: (key: keyof VerificationChecklist) => void;
  onCommitToBlockchain: () => void;
  isCommitting: boolean;
  userRole: UserRole;
  blockchainLedger: BlockchainBlock[];
  isLocked: boolean;
}

export const RightPanel: React.FC<RightPanelProps> = ({
  checklist,
  onToggleCheck,
  onCommitToBlockchain,
  isCommitting,
  userRole,
  blockchainLedger,
  isLocked
}) => {
  // Live calculated readiness score formula: (Z3 * 40%) + (Fuzzer * 30%) + (Regression * 30%)
  const z3Score = checklist.z3ProofValidated ? 40 : 0;
  const fuzzerScore = checklist.sastDastCleared && checklist.redTeamBlocked ? 30 : checklist.sastDastCleared || checklist.redTeamBlocked ? 15 : 0;
  const regressionScore = checklist.regressionPass ? 30 : 0;
  const readinessScore = z3Score + fuzzerScore + regressionScore;

  const isFullyVerified = checklist.sastDastCleared && checklist.z3ProofValidated && checklist.redTeamBlocked && checklist.regressionPass;
  const canCommit = isFullyVerified || userRole === 'Commander';

  const getScoreStroke = () => {
    if (readinessScore >= 95) return '#10b981';
    if (readinessScore >= 60) return '#f59e0b';
    return '#f43f5e';
  };

  return (
    <aside className="w-full lg:w-80 xl:w-88 flex flex-col gap-4 bg-[#0a0c10] border border-[#1f2937] rounded-lg p-4 shadow-xl shrink-0">
      
      {/* Readiness Meter Card */}
      <div className="bg-[#111827]/40 border border-[#1f2937] rounded p-4 flex flex-col items-center justify-center relative overflow-hidden">
        <div className="flex items-center justify-between w-full mb-1">
          <div className="text-[10px] text-slate-500 uppercase tracking-widest font-bold flex items-center gap-1.5">
            <Gauge className="w-3.5 h-3.5 text-emerald-400" />
            Readiness Meter
          </div>
          <span className="text-[9px] font-mono-code text-emerald-400 bg-emerald-950/60 px-2 py-0.5 rounded border border-emerald-800/40">
            HIL WEIGHTED
          </span>
        </div>

        {/* Circular Gauge / Score Display */}
        <div className="relative w-36 h-36 flex items-center justify-center my-2">
          <svg className="w-full h-full transform -rotate-90" viewBox="0 0 100 100">
            {/* Track */}
            <circle
              cx="50"
              cy="50"
              r="40"
              className="text-[#1f2937] stroke-current"
              strokeWidth="8"
              fill="transparent"
            />
            {/* Progress */}
            <circle
              cx="50"
              cy="50"
              r="40"
              stroke={getScoreStroke()}
              strokeWidth="8"
              strokeDasharray={251.2}
              strokeDashoffset={251.2 - (251.2 * readinessScore) / 100}
              strokeLinecap="round"
              fill="transparent"
              style={{
                filter: readinessScore >= 95 ? 'drop-shadow(0 0 8px rgba(16,185,129,0.6))' : 'none'
              }}
              className="transition-all duration-700 ease-out"
            />
          </svg>

          <div className="absolute flex flex-col items-center justify-center">
            <span className="text-4xl font-bold text-white tracking-tighter">
              {readinessScore}%
            </span>
            <span className="text-[10px] text-emerald-400 font-bold uppercase tracking-widest">
              {readinessScore === 100 ? 'SAFE TO DEPLOY' : readinessScore >= 60 ? 'INSPECTION REQ' : 'UNSAFE'}
            </span>
          </div>
        </div>

        {/* Formula weight breakdown */}
        <div className="w-full grid grid-cols-3 gap-1 pt-2 border-t border-[#1f2937] text-[10px] font-mono-code text-center">
          <div className="p-1 rounded bg-[#0a0c10] border border-[#1f2937]">
            <div className="text-slate-400">Z3 Proof</div>
            <div className="text-purple-300 font-bold">{z3Score}/40%</div>
          </div>
          <div className="p-1 rounded bg-[#0a0c10] border border-[#1f2937]">
            <div className="text-slate-400">Fuzzer</div>
            <div className="text-orange-300 font-bold">{fuzzerScore}/30%</div>
          </div>
          <div className="p-1 rounded bg-[#0a0c10] border border-[#1f2937]">
            <div className="text-slate-400">Regression</div>
            <div className="text-emerald-300 font-bold">{regressionScore}/30%</div>
          </div>
        </div>
      </div>

      {/* Real-Time Verification Checklist */}
      <div className="bg-[#111827]/40 border border-[#1f2937] rounded p-3.5 flex flex-col gap-2.5">
        <div className="flex items-center justify-between">
          <div className="text-[10px] text-slate-500 uppercase tracking-widest font-bold flex items-center gap-1.5">
            <ShieldCheck className="w-3.5 h-3.5 text-emerald-400" />
            Verification Checklist
          </div>
          <span className="text-[9px] font-mono-code text-slate-400">
            {Object.values(checklist).filter(Boolean).length}/4 Passed
          </span>
        </div>

        <div className="space-y-2 text-xs font-mono-code">
          
          {/* Checkbox 1: SAST/DAST */}
          <label className="flex items-start gap-2.5 p-2.5 rounded bg-[#111827] border border-[#1f2937] hover:border-slate-700 cursor-pointer transition">
            <input
              type="checkbox"
              id="check-sast-dast"
              checked={checklist.sastDastCleared}
              onChange={() => onToggleCheck('sastDastCleared')}
              className="mt-0.5 w-4 h-4 rounded bg-[#0a0c10] border-[#1f2937] text-blue-500 focus:ring-blue-500 cursor-pointer"
            />
            <div className="flex-1">
              <div className="text-slate-200 font-semibold flex items-center justify-between">
                <span>Static &amp; Dynamic Analysis</span>
                {checklist.sastDastCleared ? (
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" />
                ) : (
                  <XCircle className="w-3.5 h-3.5 text-slate-600" />
                )}
              </div>
              <p className="text-[10px] text-slate-500">Semgrep &amp; AFL++ memory passes</p>
            </div>
          </label>

          {/* Checkbox 2: Z3 Proof */}
          <label className="flex items-start gap-2.5 p-2.5 rounded bg-[#111827] border border-[#1f2937] hover:border-slate-700 cursor-pointer transition">
            <input
              type="checkbox"
              id="check-z3-proof"
              checked={checklist.z3ProofValidated}
              onChange={() => onToggleCheck('z3ProofValidated')}
              className="mt-0.5 w-4 h-4 rounded bg-[#0a0c10] border-[#1f2937] text-purple-500 focus:ring-purple-500 cursor-pointer"
            />
            <div className="flex-1">
              <div className="text-slate-200 font-semibold flex items-center justify-between">
                <span>Z3 Mathematical Proof (40%)</span>
                {checklist.z3ProofValidated ? (
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" />
                ) : (
                  <XCircle className="w-3.5 h-3.5 text-slate-600" />
                )}
              </div>
              <p className="text-[10px] text-slate-500">0 overflow theorems certified</p>
            </div>
          </label>

          {/* Checkbox 3: Red-Team Exploit */}
          <label className="flex items-start gap-2.5 p-2.5 rounded bg-[#111827] border border-[#1f2937] hover:border-slate-700 cursor-pointer transition">
            <input
              type="checkbox"
              id="check-red-team"
              checked={checklist.redTeamBlocked}
              onChange={() => onToggleCheck('redTeamBlocked')}
              className="mt-0.5 w-4 h-4 rounded bg-[#0a0c10] border-[#1f2937] text-orange-500 focus:ring-orange-500 cursor-pointer"
            />
            <div className="flex-1">
              <div className="text-slate-200 font-semibold flex items-center justify-between">
                <span>Red-Team Exploit Block</span>
                {checklist.redTeamBlocked ? (
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" />
                ) : (
                  <XCircle className="w-3.5 h-3.5 text-slate-600" />
                )}
              </div>
              <p className="text-[10px] text-slate-500">50K fuzzed ROP/Heap payloads</p>
            </div>
          </label>

          {/* Checkbox 4: Regression Pass */}
          <label className="flex items-start gap-2.5 p-2.5 rounded bg-[#111827] border border-[#1f2937] hover:border-slate-700 cursor-pointer transition">
            <input
              type="checkbox"
              id="check-regression-pass"
              checked={checklist.regressionPass}
              onChange={() => onToggleCheck('regressionPass')}
              className="mt-0.5 w-4 h-4 rounded bg-[#0a0c10] border-[#1f2937] text-emerald-500 focus:ring-emerald-500 cursor-pointer"
            />
            <div className="flex-1">
              <div className="text-slate-200 font-semibold flex items-center justify-between">
                <span>Regression Test Suite (100%)</span>
                {checklist.regressionPass ? (
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" />
                ) : (
                  <XCircle className="w-3.5 h-3.5 text-slate-600" />
                )}
              </div>
              <p className="text-[10px] text-slate-500">0 functional side effects detected</p>
            </div>
          </label>

        </div>
      </div>

      {/* Main Action Button: APPROVE & COMMIT TO BLOCKCHAIN */}
      <div>
        <button
          id="btn-approve-commit-blockchain"
          onClick={onCommitToBlockchain}
          disabled={!canCommit || isCommitting || isLocked}
          className={`w-full py-3.5 px-4 rounded-lg uppercase tracking-wider font-mono-code text-xs flex flex-col items-center justify-center transition-all ${
            canCommit && !isLocked
              ? 'bg-[#10b981] hover:bg-[#059669] text-[#050608] font-black shadow-[0_4px_20px_rgba(16,185,129,0.35)] cursor-pointer'
              : 'bg-[#111827] border border-[#1f2937] text-slate-600 cursor-not-allowed opacity-60'
          }`}
        >
          {isCommitting ? (
            <div className="flex items-center gap-2">
              <Loader2 className="w-4 h-4 animate-spin text-[#050608]" />
              <span>SEALING BLOCK &amp; DEPLOYING...</span>
            </div>
          ) : (
            <>
              <div className="flex items-center gap-1.5 text-[11px] font-bold">
                <Fingerprint className="w-4 h-4" />
                <span>APPROVE &amp; COMMIT TO BLOCKCHAIN</span>
              </div>
              <span className="text-[9px] opacity-80 font-normal tracking-normal uppercase mt-0.5">
                Cryptographic Sign &amp; Hot-Swap
              </span>
            </>
          )}
        </button>

        {!canCommit && (
          <p className="text-[10px] text-slate-500 font-mono-code text-center mt-1.5">
            Complete all 4 verification checks or switch to Commander Mode to authorize.
          </p>
        )}
      </div>

      {/* Immutable Blockchain Ledger Snapshot */}
      <div className="mt-auto bg-[#111827]/40 border border-[#1f2937] rounded p-3 text-[11px] font-mono-code">
        <div className="flex items-center justify-between text-slate-400 mb-2">
          <span className="flex items-center gap-1 text-slate-300 font-semibold text-[10px] uppercase">
            <Database className="w-3 h-3 text-cyan-400" />
            Hyperledger Fabric Ledger
          </span>
          <span className="text-[10px] text-cyan-400">Block #{blockchainLedger[0]?.blockNumber || 14890}</span>
        </div>

        {blockchainLedger[0] && (
          <div className="p-2 rounded bg-[#0a0c10] border border-[#1f2937] flex flex-col gap-1 text-[10px]">
            <div className="text-slate-400 truncate">
              Hash: <span className="text-slate-300 font-mono-code">{blockchainLedger[0].blockHash.substring(0, 18)}...</span>
            </div>
            <div className="text-slate-400 truncate">
              SHA256: <span className="text-emerald-400 font-mono-code">{blockchainLedger[0].patchHashSha256.substring(0, 16)}...</span>
            </div>
            <div className="flex items-center justify-between text-slate-400 pt-1 border-t border-[#1f2937]">
              <span className="text-slate-500">Deploy: Vertex AI</span>
              <span className="text-emerald-400 font-bold">HOT-SWAPPED</span>
            </div>
          </div>
        )}
      </div>

    </aside>
  );
};
