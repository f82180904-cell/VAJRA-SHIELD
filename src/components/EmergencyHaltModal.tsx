import React, { useState } from 'react';
import { AlertOctagon, ShieldAlert, ArrowLeft, Check, Lock, Loader2 } from 'lucide-react';
import { UserRole } from '../types';

interface EmergencyHaltModalProps {
  isOpen: boolean;
  onClose: () => void;
  onConfirmHalt: (reason: string) => void;
  userRole: UserRole;
  isHaltPending: boolean;
}

export const EmergencyHaltModal: React.FC<EmergencyHaltModalProps> = ({
  isOpen,
  onClose,
  onConfirmHalt,
  userRole,
  isHaltPending
}) => {
  const [reason, setReason] = useState('Tactical Anomaly / Commander Emergency Protocol Override');
  const [confirmed, setConfirmed] = useState(false);

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#050608]/85 backdrop-blur-sm animate-in fade-in duration-200">
      <div className="bg-[#0a0c10] border border-[#b91c1c] rounded-lg max-w-lg w-full p-6 shadow-[0_0_30px_rgba(239,68,68,0.25)] text-[#e0e0e0] flex flex-col gap-4 relative overflow-hidden">
        
        {/* Decorative Alert Bar */}
        <div className="absolute top-0 left-0 right-0 h-1 bg-[#ef4444] animate-pulse"></div>

        {/* Header */}
        <div className="flex items-start gap-3">
          <div className="p-2.5 rounded bg-[#111827] border border-[#b91c1c] text-red-500 shrink-0">
            <AlertOctagon className="w-7 h-7" />
          </div>
          <div>
            <h2 className="text-base font-mono-code font-bold text-red-500 uppercase tracking-wider flex items-center gap-2">
              EMERGENCY CIRCUIT BREAKER (KILL SWITCH)
            </h2>
            <p className="text-xs text-slate-400 font-mono-code mt-0.5">
              POST /api/v1/system/halt &mdash; Air-Gap Isolation Protocol
            </p>
          </div>
        </div>

        {/* Operational Consequences Notice */}
        <div className="bg-[#111827] border border-[#1f2937] rounded p-3.5 text-xs text-red-200 font-mono-code space-y-1.5">
          <div className="font-bold flex items-center gap-1.5 text-red-400">
            <ShieldAlert className="w-4 h-4 text-red-400" />
            OPERATIONAL CONSEQUENCES:
          </div>
          <p>&bull; Kills all parallel Semgrep AST, AFL++ fuzzer, and patch synthesis worker tasks.</p>
          <p>&bull; Locks system environment configurations to prevent configuration drift.</p>
          <p>&bull; Enforces instant rollback to last safe cryptographically verified git commit: <code className="text-white bg-[#050608] px-1 py-0.5 rounded border border-[#1f2937]">0x9f8b4a2e88c01192e47a</code>.</p>
          <p>&bull; Emits high-priority incident telemetry to Indian Armed Forces Command HQ.</p>
        </div>

        {/* Halt Reason Input */}
        <div>
          <label className="block text-xs font-mono-code font-semibold text-slate-300 uppercase mb-1">
            Emergency Halt Justification (Audit Log):
          </label>
          <input
            type="text"
            id="emergency-halt-reason-input"
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            placeholder="Enter authorization justification..."
            className="w-full bg-[#111827] border border-[#1f2937] rounded px-3 py-2 text-xs font-mono-code text-slate-200 focus:outline-none focus:border-red-500"
          />
          <span className="text-[10px] text-slate-500 font-mono-code mt-1 block">
            Authorizing Operator Role: <strong className="text-slate-300">{userRole}</strong>
          </span>
        </div>

        {/* Confirmation Checkbox */}
        <label className="flex items-center gap-2.5 p-2 rounded bg-[#111827] border border-[#1f2937] cursor-pointer">
          <input
            type="checkbox"
            id="emergency-halt-confirm-checkbox"
            checked={confirmed}
            onChange={(e) => setConfirmed(e.target.checked)}
            className="w-4 h-4 rounded bg-[#050608] border-[#1f2937] text-red-600 focus:ring-red-500 cursor-pointer"
          />
          <span className="text-xs text-slate-300 font-mono-code font-semibold">
            I confirm immediate emergency termination and air-gap lockdown.
          </span>
        </label>

        {/* Action Buttons */}
        <div className="flex items-center justify-end gap-3 pt-2 border-t border-[#1f2937]">
          <button
            id="btn-cancel-halt-modal"
            onClick={onClose}
            disabled={isHaltPending}
            className="px-4 py-2 bg-[#111827] hover:bg-[#1f2937] text-slate-300 rounded text-xs font-mono-code font-bold transition border border-[#1f2937]"
          >
            CANCEL / RETURN
          </button>

          <button
            id="btn-confirm-emergency-halt"
            onClick={() => onConfirmHalt(reason)}
            disabled={!confirmed || isHaltPending}
            className="px-5 py-2 bg-[#7f1d1d] hover:bg-[#991b1b] disabled:bg-[#3b1212] disabled:text-slate-600 text-white rounded text-xs font-mono-code font-bold uppercase tracking-wider flex items-center gap-2 border border-[#b91c1c] shadow-[0_0_10px_rgba(239,68,68,0.3)] transition"
          >
            {isHaltPending ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" />
                <span>TERMINATING AUTOMATION...</span>
              </>
            ) : (
              <>
                <Lock className="w-4 h-4" />
                <span>EXECUTE EMERGENCY HALT</span>
              </>
            )}
          </button>
        </div>

      </div>
    </div>
  );
};
