import React, { useEffect, useRef } from 'react';
import { SystemLogEntry } from '../types';
import { Terminal, Trash2, ChevronDown, ChevronUp, Shield } from 'lucide-react';

interface TerminalLogsDrawerProps {
  logs: SystemLogEntry[];
  onClearLogs: () => void;
  isOpen: boolean;
  onToggleOpen: () => void;
}

export const TerminalLogsDrawer: React.FC<TerminalLogsDrawerProps> = ({
  logs = [],
  onClearLogs,
  isOpen,
  onToggleOpen
}) => {
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (isOpen) {
      bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [logs, isOpen]);

  const getSourceBadge = (source: SystemLogEntry['source']) => {
    switch (source) {
      case 'SEMGREP':
        return 'text-blue-400 bg-[#111827] border-[#1f2937]';
      case 'AFL++':
        return 'text-rose-400 bg-[#111827] border-[#1f2937]';
      case 'GEMINI':
        return 'text-purple-400 bg-[#111827] border-[#1f2937]';
      case 'Z3_PROVER':
        return 'text-indigo-400 bg-[#111827] border-[#1f2937]';
      case 'RED_TEAM':
        return 'text-amber-400 bg-[#111827] border-[#1f2937]';
      case 'BLOCKCHAIN':
        return 'text-emerald-400 bg-[#111827] border-[#1f2937]';
      case 'VERTEX_AI':
        return 'text-blue-400 bg-[#111827] border-[#1f2937]';
      default:
        return 'text-slate-400 bg-[#111827] border-[#1f2937]';
    }
  };

  const getLevelColor = (level: SystemLogEntry['level']) => {
    switch (level) {
      case 'CRITICAL':
        return 'text-red-500 font-bold';
      case 'WARN':
        return 'text-amber-400';
      case 'SUCCESS':
        return 'text-emerald-400';
      default:
        return 'text-slate-300';
    }
  };

  return (
    <div className="border border-[#1f2937] rounded-lg bg-[#0a0c10] shadow-xl overflow-hidden mt-4">
      {/* Header bar */}
      <div className="px-4 py-2 bg-[#111827] border-b border-[#1f2937] flex items-center justify-between">
        <div
          onClick={onToggleOpen}
          className="flex items-center gap-2 cursor-pointer select-none"
        >
          <Terminal className="w-4 h-4 text-blue-400" />
          <span className="text-xs font-mono-code font-bold text-slate-200 uppercase tracking-wider">
            Autonomous Cyber-Reasoning Terminal &amp; Pipeline Telemetry Stream
          </span>
          <span className="text-[10px] px-1.5 py-0.2 rounded bg-[#0a0c10] text-slate-400 font-mono-code border border-[#1f2937]">
            {logs.length} logs
          </span>
        </div>

        <div className="flex items-center gap-2 text-xs font-mono-code">
          <button
            onClick={onClearLogs}
            className="p-1 hover:bg-[#1f2937] text-slate-400 hover:text-slate-200 rounded transition"
            title="Clear Logs"
          >
            <Trash2 className="w-3.5 h-3.5" />
          </button>
          <button
            onClick={onToggleOpen}
            className="p-1 hover:bg-[#1f2937] text-slate-400 hover:text-slate-200 rounded transition"
          >
            {isOpen ? <ChevronDown className="w-4 h-4" /> : <ChevronUp className="w-4 h-4" />}
          </button>
        </div>
      </div>

      {/* Log Body */}
      {isOpen && (
        <div className="p-3 bg-[#050608] font-mono-code text-[11px] max-h-48 overflow-y-auto space-y-1.5 select-text leading-relaxed">
          {logs.length === 0 ? (
            <div className="text-slate-600 text-center py-4">Terminal idle. Initiate a scan or full pipeline to stream stdout telemetry.</div>
          ) : (
            logs.map((log) => (
              <div key={log.id} className="flex items-start gap-2 hover:bg-[#111827]/50 p-0.5 rounded">
                <span className="text-slate-500 shrink-0 text-[10px]">{log.timestamp.split('T')[1]?.replace('Z', '') || log.timestamp}</span>
                <span className={`px-1.5 py-0.2 rounded border text-[9px] font-bold shrink-0 ${getSourceBadge(log.source)}`}>
                  {log.source}
                </span>
                <span className={`flex-1 ${getLevelColor(log.level)}`}>
                  {log.message}
                </span>
              </div>
            ))
          )}
          <div ref={bottomRef} />
        </div>
      )}
    </div>
  );
};
