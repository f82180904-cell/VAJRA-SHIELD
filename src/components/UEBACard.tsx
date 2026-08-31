import React from 'react';
import { UEBAAnomalyReport, UEBATelemetry, PlaybookActionType } from '../types';
import {
  Activity,
  AlertTriangle,
  UserX,
  ShieldCheck,
  Radio,
  Clock,
  HardDriveDownload,
  KeyRound,
  ArrowRight,
  TrendingUp,
  Cpu
} from 'lucide-react';

interface UEBACardProps {
  report: UEBAAnomalyReport | null;
  onTriggerPlaybook: (action: PlaybookActionType, targetSubnet?: string) => void;
}

export const UEBACard: React.FC<UEBACardProps> = ({ report, onTriggerPlaybook }) => {
  if (!report) {
    return (
      <div className="bg-[#0a0c10] border border-[#1f2937] rounded-lg p-4 font-mono-code text-xs text-slate-400 flex items-center justify-center min-h-[220px]">
        Loading UEBA telemetry matrix...
      </div>
    );
  }

  const score = report.overallAnomalyScore;
  const isCritical = score > 75;

  const getScoreColor = () => {
    if (score > 75) return '#ef4444'; // Red
    if (score > 50) return '#f59e0b'; // Amber
    return '#10b981'; // Emerald
  };

  return (
    <div className="bg-[#0a0c10] border border-[#1f2937] rounded-lg p-4 sm:p-5 flex flex-col gap-4 font-mono-code shadow-xl">
      
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#1f2937] pb-3">
        <div className="flex items-center gap-3">
          <div className="p-2 rounded bg-[#111827] border border-[#1f2937] text-purple-400">
            <Activity className="w-5 h-5" />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h3 className="text-sm sm:text-base font-bold text-white uppercase tracking-wider">
                User &amp; Entity Behavior Analytics (UEBA)
              </h3>
              <span className="text-[9px] px-1.5 py-0.5 rounded bg-purple-950/60 text-purple-300 border border-purple-800/40">
                ISOLATION FOREST ML
              </span>
            </div>
            <p className="text-xs text-slate-400">
              Zero-Trust continuous behavioral telemetry &amp; insider threat detection
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 text-xs">
          <span className="text-slate-400">Monitored Entities:</span>
          <span className="text-white font-bold px-2 py-0.5 rounded bg-[#111827] border border-[#1f2937]">
            {report.totalEntitiesMonitored} Nodes
          </span>
        </div>
      </div>

      {/* Main Grid: Radial Gauge + Threat Vector Distribution + Flagged Entity */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 items-stretch">
        
        {/* 1. Anomaly Radial Gauge */}
        <div className="bg-[#050608] border border-[#1f2937] rounded p-4 flex flex-col items-center justify-center relative">
          <span className="text-[10px] text-slate-500 uppercase tracking-wider font-bold mb-2">
            Network Anomaly Score
          </span>

          <div className="relative w-32 h-32 flex items-center justify-center">
            <svg className="w-full h-full transform -rotate-90" viewBox="0 0 100 100">
              <circle
                cx="50"
                cy="50"
                r="38"
                className="text-[#1f2937] stroke-current"
                strokeWidth="7"
                fill="transparent"
              />
              <circle
                cx="50"
                cy="50"
                r="38"
                stroke={getScoreColor()}
                strokeWidth="7"
                strokeDasharray={238.76}
                strokeDashoffset={238.76 - (238.76 * score) / 100}
                strokeLinecap="round"
                fill="transparent"
                className="transition-all duration-700 ease-out"
              />
            </svg>
            <div className="absolute flex flex-col items-center justify-center text-center">
              <span className="text-3xl font-bold text-white tracking-tight">{score}</span>
              <span className={`text-[9px] font-bold uppercase tracking-widest ${isCritical ? 'text-red-400 animate-pulse' : 'text-emerald-400'}`}>
                {isCritical ? 'CRITICAL RISK' : 'NORMAL RANGE'}
              </span>
            </div>
          </div>

          <div className="text-[10px] text-slate-400 mt-2 text-center">
            {isCritical ? 'Deviation detected past 75 threshold' : 'All behavioral baselines within tolerances'}
          </div>
        </div>

        {/* 2. Threat Vector Distribution */}
        <div className="bg-[#050608] border border-[#1f2937] rounded p-4 flex flex-col justify-between">
          <span className="text-[10px] text-slate-500 uppercase tracking-wider font-bold mb-2 flex items-center justify-between">
            <span>Behavioral Vector Breakdown</span>
            <TrendingUp className="w-3.5 h-3.5 text-purple-400" />
          </span>

          <div className="space-y-2.5 text-xs">
            <div>
              <div className="flex justify-between text-[11px] mb-1">
                <span className="text-slate-400 flex items-center gap-1.5">
                  <Clock className="w-3 h-3 text-amber-400" /> Off-Hours Logins (00:00-05:00 UTC)
                </span>
                <span className="text-amber-400 font-bold">{report.threatVectorDistribution?.offHoursLogin ?? 38}%</span>
              </div>
              <div className="w-full bg-[#111827] h-1.5 rounded overflow-hidden">
                <div className="bg-amber-400 h-full rounded" style={{ width: `${report.threatVectorDistribution?.offHoursLogin ?? 38}%` }} />
              </div>
            </div>

            <div>
              <div className="flex justify-between text-[11px] mb-1">
                <span className="text-slate-400 flex items-center gap-1.5">
                  <HardDriveDownload className="w-3 h-3 text-red-400" /> Egress Volume Spikes (&gt;4 GB)
                </span>
                <span className="text-red-400 font-bold">{report.threatVectorDistribution?.egressSpikes ?? 32}%</span>
              </div>
              <div className="w-full bg-[#111827] h-1.5 rounded overflow-hidden">
                <div className="bg-red-400 h-full rounded" style={{ width: `${report.threatVectorDistribution?.egressSpikes ?? 32}%` }} />
              </div>
            </div>

            <div>
              <div className="flex justify-between text-[11px] mb-1">
                <span className="text-slate-400 flex items-center gap-1.5">
                  <KeyRound className="w-3 h-3 text-purple-400" /> Privilege Escalation (sudo)
                </span>
                <span className="text-purple-400 font-bold">{report.threatVectorDistribution?.privilegeEscalation ?? 20}%</span>
              </div>
              <div className="w-full bg-[#111827] h-1.5 rounded overflow-hidden">
                <div className="bg-purple-400 h-full rounded" style={{ width: `${report.threatVectorDistribution?.privilegeEscalation ?? 20}%` }} />
              </div>
            </div>
          </div>

          <div className="text-[9px] text-slate-500 mt-2">
            Baseline continuous learning cycle: 24h rolling window
          </div>
        </div>

        {/* 3. Flagged Entity Alert & Quick Action */}
        <div className={`rounded p-4 flex flex-col justify-between border ${
          isCritical
            ? 'bg-red-950/20 border-red-500/50'
            : 'bg-[#050608] border-[#1f2937]'
        }`}>
          <div>
            <div className="flex items-center justify-between mb-2">
              <span className="text-[10px] uppercase font-bold tracking-wider text-red-400 flex items-center gap-1.5">
                <UserX className="w-3.5 h-3.5 text-red-400" />
                Active Flagged Insider Anomaly
              </span>
              <span className="text-[9px] font-bold px-1.5 py-0.5 rounded bg-red-950 text-red-300 border border-red-800">
                SCORE 88/100
              </span>
            </div>

            {(report.entities || []).filter(e => e.flagged).map((e) => (
              <div key={e.userId} className="space-y-1.5 text-xs">
                <div className="font-bold text-white">{e.entityName}</div>
                <div className="text-[11px] text-slate-400">
                  <span>Base: {e.assignedBase}</span> | <span className="text-amber-400">IP: {e.ipAddress}</span>
                </div>
                <div className="mt-2 space-y-1 text-[11px] text-red-300">
                  {(e.anomalousBehaviors || []).map((b, idx) => (
                    <div key={idx} className="flex items-start gap-1">
                      <span className="text-red-500">•</span>
                      <span>{b}</span>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>

          {/* Quick Playbook Recommendation */}
          {isCritical && (
            <div className="mt-3 pt-2.5 border-t border-red-500/30 flex flex-col gap-2">
              <div className="text-[10px] text-amber-300">
                Recommended Action: Isolate Subnet 10.0.4.0/24
              </div>
              <button
                onClick={() => onTriggerPlaybook('isolate_subnet', '10.0.4.0/24')}
                className="w-full py-1.5 bg-red-600 hover:bg-red-500 text-white rounded text-xs font-bold flex items-center justify-center gap-2 transition shadow-lg shadow-red-900/30"
              >
                <span>TRIGGER [ISOLATE SUBNET] PLAYBOOK</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          )}
        </div>

      </div>

    </div>
  );
};
