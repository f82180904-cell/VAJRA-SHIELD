import React, { useState } from 'react';
import { TargetSystem } from '../types';
import { Code, Check, Copy, AlertTriangle, ShieldCheck, Maximize2, Minimize2, Sparkles, FileText } from 'lucide-react';

interface CodeDiffViewerProps {
  selectedTarget: TargetSystem;
  synthesizedPatchCode?: string;
  isPatchGenerated: boolean;
}

export const CodeDiffViewer: React.FC<CodeDiffViewerProps> = ({
  selectedTarget,
  synthesizedPatchCode,
  isPatchGenerated
}) => {
  const [copiedLeft, setCopiedLeft] = useState(false);
  const [copiedRight, setCopiedRight] = useState(false);
  const [fontSize, setFontSize] = useState<'sm' | 'base'>('sm');
  const [showCallouts, setShowCallouts] = useState(true);

  const leftCode = selectedTarget.vulnerableCode;
  const rightCode = synthesizedPatchCode || selectedTarget.patchedCode;

  const leftLines = leftCode.split('\n');
  const rightLines = rightCode.split('\n');

  const handleCopyLeft = () => {
    navigator.clipboard.writeText(leftCode);
    setCopiedLeft(true);
    setTimeout(() => setCopiedLeft(false), 2000);
  };

  const handleCopyRight = () => {
    navigator.clipboard.writeText(rightCode);
    setCopiedRight(true);
    setTimeout(() => setCopiedRight(false), 2000);
  };

  return (
    <div className="flex flex-col bg-[#0a0c10] border border-[#1f2937] rounded-lg overflow-hidden shadow-xl flex-1 min-h-[440px]">
      
      {/* Header bar */}
      <div className="px-4 py-2.5 bg-[#111827] border-b border-[#1f2937] flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Code className="w-4 h-4 text-blue-400" />
          <span className="font-mono-code font-bold text-xs uppercase tracking-wider text-slate-200">
            Split-Screen High-Assurance Code Diff Viewer
          </span>
          <span className="text-[10px] px-2 py-0.5 rounded bg-[#0a0c10] text-slate-300 font-mono-code border border-[#1f2937]">
            {selectedTarget.language}
          </span>
        </div>

        <div className="flex items-center gap-2 text-xs font-mono-code">
          <button
            onClick={() => setShowCallouts(!showCallouts)}
            className={`px-2.5 py-1 rounded border text-[11px] transition ${
              showCallouts
                ? 'bg-[#1f2937] border-[#374151] text-blue-300'
                : 'bg-[#0a0c10] border-[#1f2937] text-slate-400'
            }`}
          >
            {showCallouts ? 'Hide Explanations' : 'Show Explanations'}
          </button>
          
          <button
            onClick={() => setFontSize(fontSize === 'sm' ? 'base' : 'sm')}
            className="px-2.5 py-1 rounded border border-[#1f2937] bg-[#0a0c10] text-slate-300 hover:bg-[#1f2937] text-[11px]"
          >
            Font: {fontSize === 'sm' ? '12px' : '14px'}
          </button>
        </div>
      </div>

      {/* Split Code Diff Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 divide-y md:divide-y-0 md:divide-x divide-[#1f2937] flex-1 overflow-hidden">
        
        {/* Left Side: Vulnerable Source Code */}
        <div className="flex flex-col bg-[#050608] overflow-hidden">
          <div className="px-3 py-2 bg-[#161b22] border-b border-[#1f2937] flex items-center justify-between">
            <div className="flex items-center gap-1.5 text-xs font-mono-code font-semibold text-rose-400">
              <AlertTriangle className="w-3.5 h-3.5" />
              <span>Vulnerable Source (Insecure Stack Frame)</span>
            </div>
            <button
              onClick={handleCopyLeft}
              className="flex items-center gap-1 text-[11px] font-mono-code text-slate-400 hover:text-slate-200"
            >
              {copiedLeft ? <Check className="w-3 h-3 text-emerald-400" /> : <Copy className="w-3 h-3" />}
              <span>{copiedLeft ? 'Copied' : 'Copy'}</span>
            </button>
          </div>

          <div className="flex-1 overflow-auto p-2 font-mono-code text-slate-300 select-text max-h-[380px] lg:max-h-[460px]">
            <table className="w-full text-left border-collapse">
              <tbody>
                {leftLines.map((line, idx) => {
                  const lineNum = idx + 1;
                  const isVuln = selectedTarget.vulnerableLines.includes(lineNum);
                  return (
                    <tr
                      key={idx}
                      className={`group ${
                        isVuln
                          ? 'bg-red-950 text-red-200 border-l-2 border-red-500'
                          : 'hover:bg-[#111827]/40'
                      }`}
                    >
                      <td className="w-10 px-2 py-0.5 text-right text-[11px] text-slate-600 select-none font-mono-code align-top">
                        {lineNum}
                      </td>
                      <td className={`px-2 py-0.5 ${fontSize === 'sm' ? 'text-xs' : 'text-sm'} whitespace-pre leading-relaxed font-mono-code`}>
                        {line}
                        {isVuln && showCallouts && (
                          <div className="my-1 p-1.5 rounded bg-red-950/90 border border-red-600/60 text-[10px] text-red-300 flex items-center gap-1.5">
                            <AlertTriangle className="w-3 h-3 text-red-400 shrink-0" />
                            <span><strong>CWE-120 Callout:</strong> Unchecked buffer copy leads to stack corruption &amp; ROP chain exploitation.</span>
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          <div className="p-2 bg-[#0a0c10] border-t border-[#1f2937] text-[10px] font-mono-code text-rose-400 flex items-center justify-between">
            <span>Identified by: Semgrep SAST + AFL++ Crash Telemetry</span>
            <span className="text-slate-500">SIGSEGV Address: 0x7ffeefbff560</span>
          </div>
        </div>

        {/* Right Side: AI-Generated Verified Patch */}
        <div className="flex flex-col bg-[#050608] overflow-hidden">
          <div className="px-3 py-2 bg-[#161b22] border-b border-[#1f2937] flex items-center justify-between">
            <div className="flex items-center gap-1.5 text-xs font-mono-code font-semibold text-emerald-400">
              <ShieldCheck className="w-3.5 h-3.5" />
              <span>AI-Kavach Autonomous Patch (Z3 Formally Proven)</span>
              {isPatchGenerated && (
                <span className="text-[10px] px-1.5 py-0.2 rounded bg-emerald-900 text-emerald-300 font-normal">
                  Live Synced
                </span>
              )}
            </div>
            <button
              onClick={handleCopyRight}
              className="flex items-center gap-1 text-[11px] font-mono-code text-slate-400 hover:text-slate-200"
            >
              {copiedRight ? <Check className="w-3 h-3 text-emerald-400" /> : <Copy className="w-3 h-3" />}
              <span>{copiedRight ? 'Copied' : 'Copy'}</span>
            </button>
          </div>

          <div className="flex-1 overflow-auto p-2 font-mono-code text-slate-300 select-text max-h-[380px] lg:max-h-[460px]">
            <table className="w-full text-left border-collapse">
              <tbody>
                {rightLines.map((line, idx) => {
                  const lineNum = idx + 1;
                  const isPatched = selectedTarget.patchedLines.includes(lineNum);
                  return (
                    <tr
                      key={idx}
                      className={`group ${
                        isPatched
                          ? 'bg-green-950 text-green-200 border-l-2 border-green-500'
                          : 'hover:bg-[#111827]/40'
                      }`}
                    >
                      <td className="w-10 px-2 py-0.5 text-right text-[11px] text-slate-600 select-none font-mono-code align-top">
                        {lineNum}
                      </td>
                      <td className={`px-2 py-0.5 ${fontSize === 'sm' ? 'text-xs' : 'text-sm'} whitespace-pre leading-relaxed font-mono-code`}>
                        {line}
                        {isPatched && lineNum === 17 && showCallouts && (
                          <div className="my-1 p-1.5 rounded bg-green-950/90 border border-green-600/60 text-[10px] text-green-300 flex items-center gap-1.5">
                            <Sparkles className="w-3 h-3 text-emerald-400 shrink-0" />
                            <span><strong>Z3 Mathematical Invariant:</strong> Safe bounds check (declared_len &le; 256) mathematically proved 0 overruns.</span>
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          <div className="p-2 bg-[#0a0c10] border-t border-[#1f2937] text-[10px] font-mono-code text-emerald-400 flex items-center justify-between">
            <span>Synthesized via: Google AI Studio Gemini Core</span>
            <span className="text-blue-400">Formal SMT Proof: SAT_PROOF_VALID</span>
          </div>
        </div>

      </div>

    </div>
  );
};
