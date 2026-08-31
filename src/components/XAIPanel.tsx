import React from 'react';
import { TargetSystem, XAIReport } from '../types';
import { BrainCircuit, ShieldAlert, Sparkles, UserCheck, CheckCircle, RefreshCw, FileText, ChevronRight } from 'lucide-react';

interface XAIPanelProps {
  selectedTarget: TargetSystem;
  xaiReport: XAIReport | null;
  onSynthesizeReport: () => void;
  isGenerating: boolean;
}

export const XAIPanel: React.FC<XAIPanelProps> = ({
  selectedTarget,
  xaiReport,
  onSynthesizeReport,
  isGenerating
}) => {
  return (
    <div className="flex flex-col bg-[#0a0c10] border border-[#1f2937] rounded-lg p-4 shadow-xl">
      
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-[#1f2937]">
        <div className="flex items-center gap-2">
          <div className="p-1.5 rounded bg-[#111827] border border-[#1f2937] text-purple-400">
            <BrainCircuit className="w-4 h-4" />
          </div>
          <div>
            <h3 className="font-mono-code font-bold text-xs uppercase tracking-wider text-slate-100 flex items-center gap-2">
              Explainable AI (XAI) Defense Assessment
            </h3>
            <p className="text-[10px] text-slate-400 font-mono-code">
              Gemini Military Leadership &amp; Technical Briefing
            </p>
          </div>
        </div>

        <button
          id="btn-re-synthesize-xai"
          onClick={onSynthesizeReport}
          disabled={isGenerating}
          className="flex items-center gap-1.5 px-3 py-1 bg-[#111827] hover:bg-[#1f2937] border border-[#1f2937] hover:border-purple-500 text-purple-300 rounded text-xs font-mono-code transition"
        >
          <RefreshCw className={`w-3 h-3 ${isGenerating ? 'animate-spin' : ''}`} />
          <span>{isGenerating ? 'Synthesizing...' : 'Regenerate Brief'}</span>
        </button>
      </div>

      {/* Main XAI Content */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-3 mt-3">
        
        {/* Threat Category & CVSS Score Metric */}
        <div className="bg-[#111827] p-3 rounded border border-[#1f2937] flex flex-col justify-between">
          <div>
            <div className="text-[10px] uppercase font-mono-code font-bold text-slate-400">
              Threat Category &amp; Severity
            </div>
            <div className="flex items-center gap-2 mt-1">
              <span className="text-2xl font-mono-code font-bold text-red-500">
                {selectedTarget.cvssScore} <span className="text-xs text-red-400 font-mono-code">CVSS v3.1</span>
              </span>
              <span className="text-[10px] px-1.5 py-0.5 rounded bg-red-950/80 text-red-300 border border-red-500/40 font-mono-code font-bold">
                {selectedTarget.severity}
              </span>
            </div>
          </div>
          
          <div className="mt-2 pt-2 border-t border-[#1f2937] text-[11px] font-mono-code text-slate-300">
            <span className="text-slate-500">Vector: </span>
            <span className="text-rose-300 font-semibold">{selectedTarget.cweId}</span>
          </div>
        </div>

        {/* Vulnerability Root Cause */}
        <div className="bg-[#111827] p-3 rounded border border-[#1f2937] flex flex-col justify-between md:col-span-2">
          <div>
            <div className="text-[10px] uppercase font-mono-code font-bold text-amber-400 flex items-center gap-1">
              <ShieldAlert className="w-3 h-3 text-amber-400" />
              Vulnerability Root Cause Analysis
            </div>
            <p className="text-xs text-slate-300 leading-relaxed font-mono-code mt-1.5">
              {xaiReport?.vulnerabilityRootCause ||
                'Telemetry frame parser accepted length field directly from network frame without validating against maximum capacity (256 bytes), allowing attackers to overflow stack memory and execute ROP chains.'}
            </p>
          </div>
          
          <div className="mt-2 text-[10px] font-mono-code text-slate-400 flex items-center gap-2">
            <span>ASM Trigger: <code className="text-amber-300 bg-[#0a0c10] px-1 py-0.5 rounded border border-[#1f2937]">memcpy(out_frame-&gt;payload_data, ...)</code></span>
            <span>Target: <code className="text-blue-300 bg-[#0a0c10] px-1 py-0.5 rounded border border-[#1f2937]">RBP/RIP Registers</code></span>
          </div>
        </div>

      </div>

      {/* Fix Strategy & Executive Briefing */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-3 mt-3">
        
        {/* Fix Strategy Breakdown */}
        <div className="bg-[#111827] p-3 rounded border border-[#1f2937]">
          <div className="text-[10px] uppercase font-mono-code font-bold text-emerald-400 flex items-center gap-1">
            <CheckCircle className="w-3 h-3 text-emerald-400" />
            Autonomous Fix Strategy Breakdown
          </div>
          <ul className="mt-2 space-y-1.5 text-xs text-slate-300 font-mono-code">
            <li className="flex items-start gap-1.5">
              <ChevronRight className="w-3.5 h-3.5 text-emerald-400 shrink-0 mt-0.5" />
              <span><strong>Explicit Bounds Gate:</strong> Enforces <code className="text-emerald-300">declared_len &le; 256</code> upper limit.</span>
            </li>
            <li className="flex items-start gap-1.5">
              <ChevronRight className="w-3.5 h-3.5 text-emerald-400 shrink-0 mt-0.5" />
              <span><strong>Underflow Guard:</strong> Ensures packet buffer contains at least <code className="text-emerald-300">declared_len</code> bytes.</span>
            </li>
            <li className="flex items-start gap-1.5">
              <ChevronRight className="w-3.5 h-3.5 text-emerald-400 shrink-0 mt-0.5" />
              <span><strong>Memory Zeroization:</strong> Nulls remnant bytes to thwart cold memory extraction.</span>
            </li>
          </ul>
        </div>

        {/* Executive Military Briefing */}
        <div className="bg-[#111827] p-3 rounded border border-[#1f2937]">
          <div className="text-[10px] uppercase font-mono-code font-bold text-purple-300 flex items-center gap-1">
            <Sparkles className="w-3 h-3 text-purple-400" />
            Command Center Plain-Language Briefing
          </div>
          <p className="text-xs text-slate-200 leading-relaxed mt-2">
            {xaiReport?.executiveBriefing ||
              'Critical threat CVE-2026-8812 remediated autonomously. The patch introduces strict mathematical boundary guards certified by Z3 SMT solver. Over 50,000 automated exploit attempts failed with 0 crashes. Approved for Commander seal.'}
          </p>
          <div className="mt-2 pt-2 border-t border-[#1f2937] flex items-center justify-between text-[10px] font-mono-code text-slate-400">
            <span className="flex items-center gap-1">
              <UserCheck className="w-3 h-3 text-emerald-400" />
              HIL Review Required: YES
            </span>
            <span className="text-slate-500">Compliance: CERT-In Defense v3</span>
          </div>
        </div>

      </div>

    </div>
  );
};
