import React, { useState, useEffect } from 'react';
import { TargetNode } from '../types';
import {
  X,
  Cpu,
  Terminal,
  CheckCircle2,
  Loader2,
  Shield,
  Activity,
  Layers,
  Sparkles,
  Zap
} from 'lucide-react';

interface AgentDeployModalProps {
  node: TargetNode | null;
  isOpen: boolean;
  onClose: () => void;
  onDeploymentComplete: (nodeId: string) => void;
}

export const AgentDeployModal: React.FC<AgentDeployModalProps> = ({
  node,
  isOpen,
  onClose,
  onDeploymentComplete
}) => {
  const [stage, setStage] = useState<number>(0);
  const [logs, setLogs] = useState<string[]>([]);
  const [isDone, setIsDone] = useState(false);

  useEffect(() => {
    if (!isOpen || !node) {
      setStage(0);
      setLogs([]);
      setIsDone(false);
      return;
    }

    setLogs([
      `[+] Connecting to target node ${node.id} via secure ${node.protocol} channel...`,
      `[+] Establishing hardware root-of-trust with endpoint ${node.endpoint}...`
    ]);

    const timer1 = setTimeout(() => {
      setStage(1);
      setLogs((prev) => [
        ...prev,
        `[+] Verifying Linux kernel compatibility: Kernel 6.1.0-mil-def (BTF/CO-RE enabled)`,
        `[+] Compiling eBPF bytecode using LLVM/Clang target=bpf with -O2 optimization...`,
        `[+] Emitting bytecode: vajra_telemetry_probe.o (Hash: sha256:d89e7c3a...)`
      ]);
    }, 1200);

    const timer2 = setTimeout(() => {
      setStage(2);
      setLogs((prev) => [
        ...prev,
        `[+] Loading eBPF program into kernel space via sys_bpf(BPF_PROG_LOAD)...`,
        `[+] Kernel BPF verifier: 14,892 instructions checked, 0 safety violations. OK.`,
        `[+] Attaching tracepoint: sys_enter_execve (Process execution monitor)`,
        `[+] Attaching tracepoint: sys_enter_ptrace (Anti-debugging & Code injection guard)`,
        `[+] Attaching kprobe: tcp_v4_connect (Real-time network socket watcher)`,
        `[+] Attaching LSM hook: security_bprm_check (Zero-Trust binary attestation)`
      ]);
    }, 2600);

    const timer3 = setTimeout(() => {
      setStage(3);
      setLogs((prev) => [
        ...prev,
        `[+] Initializing ring buffer (4096 KB) for zero-copy low-latency telemetry export...`,
        `[+] Binding gRPC telemetry client to Vajra-Shield C2 mesh at 10.240.0.1:8443...`,
        `[✓] eBPF Defense Agent v3.0.4 successfully attached and streaming in real-time.`,
        `[✓] Memory drift rate: 0.00% | Syscall latency overhead: < 1.2μs`
      ]);
      setIsDone(true);
      onDeploymentComplete(node.id);
    }, 4200);

    return () => {
      clearTimeout(timer1);
      clearTimeout(timer2);
      clearTimeout(timer3);
    };
  }, [isOpen, node]);

  if (!isOpen || !node) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 backdrop-blur-sm p-3 sm:p-4 font-mono-code">
      <div className="bg-[#090A0F] border border-[#1f2937] rounded-xl max-w-2xl w-full flex flex-col shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        
        {/* Modal Header */}
        <div className="p-4 bg-[#111827] border-b border-[#1f2937] flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <div className="p-1.5 rounded bg-emerald-950 border border-emerald-700/60 text-emerald-400">
              <Cpu className="w-4 h-4" />
            </div>
            <div>
              <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
                Deploy Defense Telemetry Agent (eBPF)
              </h3>
              <p className="text-[11px] text-slate-400">
                Target: {node.name} &bull; <span className="text-emerald-400">{node.endpoint}</span>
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

        {/* Progress Stages Bar */}
        <div className="bg-[#0c0e14] px-6 py-3 border-b border-[#1f2937] flex items-center justify-between text-xs">
          {[
            { num: 0, label: 'Handshake' },
            { num: 1, label: 'Compile Bytecode' },
            { num: 2, label: 'Attach Probes' },
            { num: 3, label: 'Stream Active' }
          ].map((s) => (
            <div key={s.num} className="flex items-center gap-2">
              <div className={`w-5 h-5 rounded-full flex items-center justify-center text-[10px] font-bold ${
                stage > s.num
                  ? 'bg-emerald-600 text-white'
                  : stage === s.num
                  ? 'bg-emerald-950 text-emerald-400 border border-emerald-500 animate-pulse'
                  : 'bg-[#1f2937] text-slate-500'
              }`}>
                {stage > s.num ? '✓' : s.num + 1}
              </div>
              <span className={`text-[11px] ${stage >= s.num ? 'text-slate-200 font-semibold' : 'text-slate-500'}`}>
                {s.label}
              </span>
            </div>
          ))}
        </div>

        {/* Modal Body: Live Terminal Logs */}
        <div className="p-4 bg-[#050608] space-y-3">
          <div className="flex items-center justify-between text-[11px] text-slate-400 pb-2 border-b border-[#1f2937]">
            <span className="flex items-center gap-1.5">
              <Terminal className="w-3.5 h-3.5 text-emerald-400" />
              eBPF Kernel Probe Loader Console
            </span>
            <span className="text-emerald-400 flex items-center gap-1 text-[10px]">
              {!isDone ? <Loader2 className="w-3 h-3 animate-spin" /> : <CheckCircle2 className="w-3 h-3 text-emerald-400" />}
              {isDone ? 'DEPLOYMENT SEALED' : 'EXECUTING ATTACH'}
            </span>
          </div>

          <div className="h-60 overflow-y-auto space-y-1 text-[11px] font-mono text-slate-300 pr-1">
            {logs.map((log, i) => (
              <div key={i} className="flex items-start gap-2">
                <span className="text-slate-600 select-none">&gt;</span>
                <span className={
                  log.includes('[✓]') ? 'text-emerald-300 font-bold' :
                  log.includes('verifier') || log.includes('tracepoint') || log.includes('kprobe') ? 'text-purple-300' :
                  log.includes('Compiling') || log.includes('Emitting') ? 'text-amber-300' :
                  'text-slate-300'
                }>
                  {log}
                </span>
              </div>
            ))}
          </div>

          {/* Telemetry Live Probe Stats if complete */}
          {isDone && (
            <div className="p-3 rounded bg-[#111827] border border-emerald-500/40 grid grid-cols-3 gap-2 text-[10px]">
              <div>
                <span className="text-slate-400 block">Monitored Syscalls:</span>
                <span className="text-emerald-400 font-bold">sys_execve, ptrace, connect</span>
              </div>
              <div>
                <span className="text-slate-400 block">Overhead Latency:</span>
                <span className="text-slate-200 font-bold">&lt; 1.2 μs / call</span>
              </div>
              <div>
                <span className="text-slate-400 block">Telemetry State:</span>
                <span className="text-emerald-400 font-bold">SECURE_ACTIVE (STREAMING)</span>
              </div>
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="p-4 bg-[#111827] border-t border-[#1f2937] flex items-center justify-between">
          <span className="text-[11px] text-slate-400">
            Defense eBPF CO-RE runtime attached with kernel bypass security.
          </span>

          <button
            onClick={onClose}
            disabled={!isDone}
            className={`px-4 py-1.5 rounded text-xs font-bold transition flex items-center gap-1.5 ${
              isDone
                ? 'bg-emerald-600 hover:bg-emerald-500 text-white shadow-[0_0_10px_rgba(16,185,129,0.4)]'
                : 'bg-[#1f2937] text-slate-500 cursor-not-allowed'
            }`}
          >
            <CheckCircle2 className="w-3.5 h-3.5" />
            <span>{isDone ? 'Close & View Telemetry' : 'Deploying Probe...'}</span>
          </button>
        </div>

      </div>
    </div>
  );
};
