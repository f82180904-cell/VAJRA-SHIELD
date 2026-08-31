import React, { useState } from 'react';
import { FASTAPI_BACKEND_CODE } from '../data/fastapiCode';
import { FileCode, Copy, Check, Download, Play, Terminal, Shield, CheckCircle, Database } from 'lucide-react';

interface FastAPICodeViewerProps {
  onTriggerEndpointSim?: (endpoint: string) => void;
}

export const FastAPICodeViewer: React.FC<FastAPICodeViewerProps> = ({ onTriggerEndpointSim }) => {
  const [copied, setCopied] = useState(false);
  const [activeEndpointTab, setActiveEndpointTab] = useState<string>('all');
  const [selectedEndpointResult, setSelectedEndpointResult] = useState<string | null>(null);
  const [isCallingEndpoint, setIsCallingEndpoint] = useState(false);

  const handleCopyCode = () => {
    navigator.clipboard.writeText(FASTAPI_BACKEND_CODE);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const handleDownloadPy = () => {
    const blob = new Blob([FASTAPI_BACKEND_CODE], { type: 'text/x-python' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'ai_kavach_fastapi_backend.py';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  const testEndpoint = async (route: string, method: string, payload: any) => {
    setIsCallingEndpoint(true);
    setSelectedEndpointResult(null);
    try {
      const res = await fetch(route, {
        method,
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });
      const data = await res.json();
      setSelectedEndpointResult(JSON.stringify(data, null, 2));
    } catch (err: any) {
      setSelectedEndpointResult(JSON.stringify({ error: err.message }, null, 2));
    } finally {
      setIsCallingEndpoint(false);
    }
  };

  return (
    <div className="flex flex-col gap-4 bg-[#0a0c10] border border-[#1f2937] rounded-lg p-4 shadow-xl max-w-[1920px] mx-auto w-full">
      
      {/* Top Banner */}
      <div className="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-[#1f2937]">
        <div className="flex items-center gap-3">
          <div className="p-2.5 rounded bg-[#111827] border border-[#1f2937] text-blue-400">
            <FileCode className="w-6 h-6" />
          </div>
          <div>
            <h2 className="text-base sm:text-lg font-mono-code font-bold text-white flex items-center gap-2">
              Production Python FastAPI Backend &amp; Microservices Architecture
            </h2>
            <p className="text-xs text-slate-400 font-mono-code">
              Military Evaluation Compliance | Z3 Theorem Prover | Google GenAI SDK | Hyperledger Fabric
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={handleCopyCode}
            className="flex items-center gap-1.5 px-3 py-1.5 bg-[#111827] hover:bg-[#1f2937] border border-[#1f2937] rounded text-xs font-mono-code text-slate-200 transition"
          >
            {copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5 text-slate-400" />}
            <span>{copied ? 'Code Copied' : 'Copy Python Source'}</span>
          </button>

          <button
            onClick={handleDownloadPy}
            className="flex items-center gap-1.5 px-3 py-1.5 bg-[#1f2937] hover:bg-[#374151] border border-[#374151] text-white rounded text-xs font-mono-code font-bold uppercase transition"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Download .py</span>
          </button>
        </div>
      </div>

      {/* Endpoint Live Test Sandbox Bar */}
      <div className="bg-[#111827] border border-[#1f2937] rounded p-3.5">
        <div className="flex items-center justify-between mb-2">
          <span className="text-xs font-mono-code font-semibold text-blue-400 uppercase tracking-wider flex items-center gap-1.5">
            <Terminal className="w-3.5 h-3.5 text-blue-400" />
            Live Military Microservices Sandbox Tester
          </span>
          <span className="text-[10px] text-slate-500 font-mono-code">Async FastAPI Handlers</span>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-2">
          <button
            onClick={() => testEndpoint('/api/v1/scanner/start', 'POST', { targetSystemId: 'scada-c2-grid' })}
            className="p-2 rounded bg-[#0a0c10] hover:bg-[#1f2937] border border-[#1f2937] text-left text-xs font-mono-code text-slate-200 transition flex flex-col gap-0.5"
          >
            <span className="text-blue-400 font-bold text-[10px]">POST /api/v1/scanner</span>
            <span className="text-[11px] truncate">1. Semgrep &amp; AFL++</span>
          </button>

          <button
            onClick={() => testEndpoint('/api/v1/patch/generate', 'POST', { targetSystemId: 'scada-c2-grid', cweId: 'CWE-120' })}
            className="p-2 rounded bg-[#0a0c10] hover:bg-[#1f2937] border border-[#1f2937] text-left text-xs font-mono-code text-slate-200 transition flex flex-col gap-0.5"
          >
            <span className="text-purple-400 font-bold text-[10px]">POST /api/v1/patch</span>
            <span className="text-[11px] truncate">2. Gemini 3.7 Pro</span>
          </button>

          <button
            onClick={() => testEndpoint('/api/v1/formal/verify', 'POST', { targetSystemId: 'scada-c2-grid' })}
            className="p-2 rounded bg-[#0a0c10] hover:bg-[#1f2937] border border-[#1f2937] text-left text-xs font-mono-code text-slate-200 transition flex flex-col gap-0.5"
          >
            <span className="text-indigo-400 font-bold text-[10px]">POST /api/v1/formal</span>
            <span className="text-[11px] truncate">3. Z3 SMT Prover</span>
          </button>

          <button
            onClick={() => testEndpoint('/api/v1/redteam/simulate', 'POST', { fuzzTestIterations: 50000 })}
            className="p-2 rounded bg-[#0a0c10] hover:bg-[#1f2937] border border-[#1f2937] text-left text-xs font-mono-code text-slate-200 transition flex flex-col gap-0.5"
          >
            <span className="text-amber-400 font-bold text-[10px]">POST /api/v1/redteam</span>
            <span className="text-[11px] truncate">4. Exploit Suite</span>
          </button>

          <button
            onClick={() => testEndpoint('/api/v1/explainability/synthesize', 'POST', { cveId: 'CVE-2026-8812', cvssScore: 9.8 })}
            className="p-2 rounded bg-[#0a0c10] hover:bg-[#1f2937] border border-[#1f2937] text-left text-xs font-mono-code text-slate-200 transition flex flex-col gap-0.5"
          >
            <span className="text-emerald-400 font-bold text-[10px]">POST /api/v1/xai</span>
            <span className="text-[11px] truncate">5. Executive XAI</span>
          </button>

          <button
            onClick={() => testEndpoint('/api/v1/system/halt', 'POST', { reason: 'Sandbox Verification Test' })}
            className="p-2 rounded bg-[#0a0c10] hover:bg-red-950/60 border border-red-900/60 text-left text-xs font-mono-code text-red-300 transition flex flex-col gap-0.5"
          >
            <span className="text-red-400 font-bold text-[10px]">POST /api/v1/halt</span>
            <span className="text-[11px] truncate">6. Circuit Breaker</span>
          </button>
        </div>

        {/* Live response window if clicked */}
        {selectedEndpointResult && (
          <div className="mt-3 p-3 bg-[#050608] rounded border border-[#1f2937] text-xs font-mono-code text-slate-300 max-h-48 overflow-auto">
            <div className="text-slate-500 mb-1 flex items-center justify-between">
              <span>Endpoint JSON Response:</span>
              <button onClick={() => setSelectedEndpointResult(null)} className="text-slate-400 hover:text-white">Clear</button>
            </div>
            <pre className="text-emerald-400">{selectedEndpointResult}</pre>
          </div>
        )}
      </div>

      {/* Code Viewer */}
      <div className="bg-[#050608] border border-[#1f2937] rounded-lg overflow-hidden shadow-inner flex flex-col">
        <div className="px-4 py-2 bg-[#111827] border-b border-[#1f2937] flex items-center justify-between text-xs font-mono-code text-slate-400">
          <div className="flex items-center gap-2">
            <span className="w-2.5 h-2.5 rounded-full bg-rose-500"></span>
            <span className="w-2.5 h-2.5 rounded-full bg-amber-500"></span>
            <span className="w-2.5 h-2.5 rounded-full bg-emerald-500"></span>
            <span className="text-slate-300 font-semibold ml-2">ai_kavach_backend.py &mdash; FastAPI + Z3-Py + Gemini</span>
          </div>
          <span>Python 3.11+ / AsyncIO Architecture</span>
        </div>

        <div className="p-4 overflow-auto max-h-[600px] text-xs font-mono-code text-slate-300 leading-relaxed select-text">
          <pre className="text-slate-200">
            {FASTAPI_BACKEND_CODE}
          </pre>
        </div>
      </div>

    </div>
  );
};
