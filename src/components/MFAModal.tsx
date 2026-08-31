import React, { useState } from 'react';
import { MFAGuardedActionType, UserRole } from '../types';
import { ShieldCheck, Lock, KeyRound, Key, AlertTriangle, Loader2, CheckCircle2, X } from 'lucide-react';

interface MFAModalProps {
  isOpen: boolean;
  actionType: MFAGuardedActionType;
  operatorRole: UserRole;
  onClose: () => void;
  onSuccess: (sessionNonce: string) => void;
}

export const MFAModal: React.FC<MFAModalProps> = ({
  isOpen,
  actionType,
  operatorRole,
  onClose,
  onSuccess
}) => {
  const [tokenInput, setTokenInput] = useState('');
  const [isVerifying, setIsVerifying] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  if (!isOpen) return null;

  const getActionDetails = () => {
    switch (actionType) {
      case 'DEPLOY_PATCH':
        return {
          title: 'AUTHORIZE HOT-SWAP PATCH DEPLOYMENT',
          description: 'Applying autonomous C/C++ memory-safe patch to critical defense infrastructure and committing cryptographic block to Hyperledger Fabric.',
          badgeColor: 'bg-emerald-950/80 text-emerald-300 border-emerald-500/40',
          confirmBtn: 'bg-emerald-600 hover:bg-emerald-500 text-white'
        };
      case 'EMERGENCY_HALT':
        return {
          title: 'AUTHORIZE EMERGENCY AIR-GAP HALT',
          description: 'Severing external telemetry interfaces, terminating automated pipelines, and reverting system to verified offline military baseline.',
          badgeColor: 'bg-red-950/80 text-red-300 border-red-500/40',
          confirmBtn: 'bg-red-600 hover:bg-red-500 text-white'
        };
      case 'ROLLBACK_CODE':
        return {
          title: 'AUTHORIZE BASELINE ROLLBACK',
          description: 'Restoring target firmware to last verified golden commit hash on secure military storage.',
          badgeColor: 'bg-amber-950/80 text-amber-300 border-amber-500/40',
          confirmBtn: 'bg-amber-600 hover:bg-amber-500 text-white'
        };
    }
  };

  const details = getActionDetails();

  const handleVerify = async (tokenToUse?: string) => {
    const token = tokenToUse || tokenInput.trim();
    if (!token) {
      setErrorMsg('Please enter a 6-digit TOTP code or tap your Hardware Token.');
      return;
    }

    setIsVerifying(true);
    setErrorMsg(null);

    try {
      const res = await fetch('/api/v1/auth/mfa-verify', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          token,
          actionType,
          operatorRole
        })
      });

      const data = await res.json();

      if (res.ok && data.verified) {
        setSuccessMsg(data.message || 'MFA Authorization Granted.');
        setTimeout(() => {
          onSuccess(data.sessionNonce);
          onClose();
          setTokenInput('');
          setSuccessMsg(null);
        }, 600);
      } else {
        setErrorMsg(data.message || 'MFA Verification failed. Invalid or expired token.');
      }
    } catch (e: any) {
      // Offline fallback simulation
      if (token.length >= 6) {
        setSuccessMsg('Zero Trust Token Validated (Offline Simulation).');
        setTimeout(() => {
          onSuccess(`MFA-LOCAL-${Date.now()}`);
          onClose();
          setTokenInput('');
          setSuccessMsg(null);
        }, 600);
      } else {
        setErrorMsg('MFA verification error. Please ensure 6 digits are provided.');
      }
    } finally {
      setIsVerifying(false);
    }
  };

  // Quick simulate YubiKey tap
  const handleSimulateYubiKey = () => {
    setTokenInput('YUBIKEY_FIPS_140_2_AUTH');
    handleVerify('YUBIKEY_FIPS_140_2_AUTH');
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80 backdrop-blur-md animate-in fade-in duration-200">
      <div className="bg-[#090A0F] border border-[#1f2937] w-full max-w-md rounded-lg shadow-2xl p-5 sm:p-6 flex flex-col gap-4 text-[#e0e0e0] font-mono-code relative">
        
        {/* Close Button */}
        <button
          onClick={onClose}
          className="absolute top-4 right-4 text-slate-500 hover:text-slate-200 p-1 rounded transition"
        >
          <X className="w-4 h-4" />
        </button>

        {/* Header */}
        <div className="flex items-start gap-3">
          <div className="p-2.5 rounded bg-[#111827] border border-[#1f2937] text-emerald-400 shrink-0">
            <Lock className="w-5 h-5" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <span className="text-[10px] text-emerald-400 font-bold uppercase tracking-widest">
                ZERO TRUST MFA AUTHORIZATION
              </span>
            </div>
            <h3 className="text-sm sm:text-base font-bold text-white mt-0.5 tracking-tight">
              {details.title}
            </h3>
          </div>
        </div>

        {/* Action description */}
        <div className="p-3 rounded bg-[#111827]/60 border border-[#1f2937] text-xs text-slate-300 leading-relaxed">
          <p>{details.description}</p>
          <div className="mt-2 pt-2 border-t border-[#1f2937] flex items-center justify-between text-[11px]">
            <span className="text-slate-400">Operator Context:</span>
            <span className="text-emerald-400 font-bold">{operatorRole}</span>
          </div>
        </div>

        {/* Input Form */}
        <div className="flex flex-col gap-2.5">
          <label className="text-xs text-slate-300 font-bold flex items-center justify-between">
            <span className="flex items-center gap-1.5">
              <KeyRound className="w-3.5 h-3.5 text-emerald-400" />
              Enter 6-Digit TOTP Passcode:
            </span>
            <span className="text-[10px] text-slate-500 font-normal">Test code: 108924</span>
          </label>

          <div className="flex items-center gap-2">
            <input
              type="text"
              maxLength={32}
              value={tokenInput}
              onChange={(e) => setTokenInput(e.target.value)}
              placeholder="e.g. 108924"
              className="flex-1 bg-[#111827] border border-[#1f2937] focus:border-emerald-500 focus:outline-none rounded px-3 py-2 text-sm text-center tracking-widest font-bold text-white placeholder:text-slate-600"
              onKeyDown={(e) => {
                if (e.key === 'Enter') handleVerify();
              }}
              autoFocus
            />
            
            <button
              type="button"
              onClick={handleSimulateYubiKey}
              disabled={isVerifying}
              title="Simulate hardware cryptographic key touch"
              className="px-3 py-2 bg-[#111827] hover:bg-[#1f2937] border border-[#1f2937] text-slate-300 text-xs rounded font-bold flex items-center gap-1.5 shrink-0 transition"
            >
              <Key className="w-3.5 h-3.5 text-amber-400" />
              <span>Tap YubiKey</span>
            </button>
          </div>

          {/* Error Message */}
          {errorMsg && (
            <div className="p-2 rounded bg-red-950/80 border border-red-500/50 text-red-300 text-xs flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 shrink-0" />
              <span>{errorMsg}</span>
            </div>
          )}

          {/* Success Message */}
          {successMsg && (
            <div className="p-2 rounded bg-emerald-950/80 border border-emerald-500/50 text-emerald-300 text-xs flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 shrink-0" />
              <span>{successMsg}</span>
            </div>
          )}
        </div>

        {/* Buttons */}
        <div className="flex items-center justify-end gap-2.5 pt-2 border-t border-[#1f2937]">
          <button
            type="button"
            onClick={onClose}
            disabled={isVerifying}
            className="px-4 py-2 bg-[#111827] hover:bg-[#1f2937] border border-[#1f2937] text-slate-400 hover:text-slate-200 text-xs rounded transition"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={() => handleVerify()}
            disabled={isVerifying}
            className={`px-4 py-2 ${details.confirmBtn} text-xs font-bold rounded flex items-center gap-2 transition`}
          >
            {isVerifying ? (
              <>
                <Loader2 className="w-3.5 h-3.5 animate-spin" />
                <span>Verifying Cryptographic Token...</span>
              </>
            ) : (
              <>
                <ShieldCheck className="w-3.5 h-3.5" />
                <span>Verify &amp; Proceed</span>
              </>
            )}
          </button>
        </div>

      </div>
    </div>
  );
};
