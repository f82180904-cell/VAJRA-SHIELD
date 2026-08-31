export type UserRole = 'Commander' | 'Analyst' | 'Auditor' | 'Operator';

export type SystemStatus = 'monitoring' | 'patching' | 'breached' | 'halted' | 'deployed';

export type ActiveTab = 'console' | 'node-manager' | 'code-diff' | 'fastapi-backend' | 'presentation-deck' | 'blockchain-ledger' | 'ueba-matrix';

export type NodeSystemState = 'SECURE_ACTIVE' | 'HANDSHAKE_PENDING' | 'DEGRADED' | 'ISOLATED';

export type ConnectionProtocol = 'gRPC' | 'REST (HTTPS)' | 'Modbus-TCP' | 'IEC 60870-5-104';

export type AuthConfigType = 'mTLS Certificate' | 'API Token' | 'HSM Public Key';

export interface TargetNode {
  id: string;
  name: string;
  codename: string;
  endpoint: string; // IP, Hostname, or Subnet block
  protocol: ConnectionProtocol;
  authType: AuthConfigType;
  systemState: NodeSystemState;
  unitCategory: 'SCADA Unit' | 'Tactical Relay' | 'Naval Sonar' | 'Air Defense Radar' | 'SIEM Pipeline' | 'External Server';
  assignedBase: string;
  commandRegion: 'Northern Command' | 'Western Command' | 'Eastern Command' | 'Southern Naval Command' | 'Strategic Air Command';
  tlsVersion?: string;
  cipherSuite?: string;
  latencyMs?: number;
  connectivityScore?: number; // 0-100
  ebpfAgentStatus: 'INSTALLED' | 'NOT_INSTALLED' | 'DEPLOYING' | 'STREAMING';
  lastTelemetryHeartbeat: string;
  trafficRxTx?: string;
  sysCallFilterRulesCount?: number;
  authConfigDetails?: {
    certSerial?: string;
    tokenExpiry?: string;
    hsmSlotId?: string;
    publicKeyFingerprint?: string;
  };
  deployedAgentVersion?: string;
  notes?: string;
}

export interface TargetSystem {
  id: string;
  name: string;
  codename: string;
  category: string;
  language: string;
  cveId: string;
  cweId: string;
  cvssScore: number;
  severity: 'CRITICAL' | 'HIGH' | 'MEDIUM';
  description: string;
  vulnerableCode: string;
  patchedCode: string;
  vulnerableLines: number[];
  patchedLines: number[];
}

export interface ScanResult {
  scanId: string;
  timestamp: string;
  targetId: string;
  sastTool: string;
  sastFindingsCount: number;
  sastFindings: Array<{
    ruleId: string;
    message: string;
    line: number;
    severity: string;
    cwe: string;
  }>;
  dastTool: string;
  dastCrashesCount: number;
  dastExecsPerSec: number;
  dastUniqueHangs: number;
  dastCrashSignal: string;
  crashAddress: string;
  status: 'COMPLETED' | 'IN_PROGRESS' | 'FAILED';
  signatureSource?: 'LOCAL_YARA_SIGMA_OFFLINE' | 'CLOUD_THREAT_INTEL';
}

export interface Z3VerificationResult {
  verified: boolean;
  status: 'SAT_PROOF_VALID' | 'UNSAT_VIOLATION' | 'PENDING';
  executionTimeMs: number;
  theoremsChecked: number;
  theoremsPassed: number;
  memorySafetyProof: string;
  invariants: string[];
  smtLibConstraints: string[];
  proofTreeSummary: string;
}

export interface RedTeamSimulationResult {
  totalPayloads: number;
  blockedCount: number;
  blockRatePercent: number;
  ropChainsBlocked: number;
  heapSprayBlocked: number;
  formatStringBlocked: number;
  fuzzIterations: number;
  crashCountAfterPatch: number;
  status: 'ALL_ATTACKS_BLOCKED' | 'EXPLOIT_DETECTED' | 'PENDING';
}

export interface XAIReport {
  cveId: string;
  cvssScore: number;
  cvssVector: string;
  threatCategory: string;
  vulnerabilityRootCause: string;
  fixStrategySummary: string;
  executiveBriefing: string;
  militaryImpactAssessment: string;
  hilRequirementNote: string;
  generatedBy: string;
  timestamp: string;
  inferenceMode?: 'EMBEDDED_OLLAMA_LOCAL' | 'GEMINI_AIR_GAP_SIM';
}

export interface VerificationChecklist {
  sastDastCleared: boolean;
  z3ProofValidated: boolean;
  redTeamBlocked: boolean;
  regressionPass: boolean;
}

export interface BlockchainBlock {
  blockNumber: number;
  blockHash: string;
  previousHash: string;
  patchHashSha256: string;
  actionType: 'AUTONOMOUS_PATCH_DEPLOY' | 'EMERGENCY_CIRCUIT_HALT' | 'PLAYBOOK_ISOLATION' | 'BASELINE_ROLLBACK' | 'KEY_ROTATION';
  targetSystem: string;
  cveId: string;
  committerRole: string;
  committerSignature: string;
  timestamp: string;
  vertexAiDeploymentId: string;
  clusterEndpoint: string;
  verificationAuditState: string;
  status: 'COMMITTED' | 'DEPLOYED' | 'FAILED';
  verificationStatus?: 'VERIFIED' | 'TAMPER_DETECTED' | 'UNVERIFIED' | 'VERIFYING';
  lastVerifiedAt?: string;
  peerValidationDetail?: string;
}

export type PlaybookActionType = 'isolate_subnet' | 'flush_iptables' | 'rotate_credentials';

export interface PlaybookExecutionResult {
  action: PlaybookActionType;
  actionTitle: string;
  status: 'SUCCESS' | 'EXECUTING' | 'FAILED';
  targetSubnetOrScope: string;
  executionTimestamp: string;
  logs: string[];
  executionTimeMs: number;
  ansiblePlaybook: string;
  iptablesRulesAppliedCount: number;
  mitigationConfirmationHash: string;
  blockNumber?: number;
  blockHash?: string;
}

export interface UEBATelemetry {
  userId: string;
  entityName: string;
  role: string;
  assignedBase: string;
  ipAddress: string;
  loginHourUtc: number;
  egressVolumeGb: number;
  escalationAttempts: number;
  anomalousBehaviors: string[];
  anomalyScore: number;
  flagged: boolean;
  status: 'NORMAL' | 'SUSPICIOUS' | 'CRITICAL_INSIDER_ALERT';
}

export interface UEBAAnomalyReport {
  overallAnomalyScore: number;
  modelType: string;
  evaluationTimestamp: string;
  totalEntitiesMonitored: number;
  flaggedEntitiesCount: number;
  entities: UEBATelemetry[];
  threatVectorDistribution: {
    offHoursLogin: number;
    egressSpikes: number;
    privilegeEscalation: number;
    unauthorizedTerminalAccess: number;
  };
  recommendedPlaybookAction: PlaybookActionType | null;
  airGappedModelIsolation: boolean;
}

export type MFAGuardedActionType = 'DEPLOY_PATCH' | 'EMERGENCY_HALT' | 'ROLLBACK_CODE';

export interface MFAVerificationRequest {
  token: string;
  actionType: MFAGuardedActionType;
  operatorRole: UserRole;
  hardwareTokenSerial?: string;
}

export interface MFAVerificationResponse {
  verified: boolean;
  tokenType: 'TOTP_RFC6238' | 'YUBIKEY_FIPS_140_2';
  authenticatedOperator: string;
  sessionNonce: string;
  authorizedScope: string;
  message: string;
  timestamp: string;
}

export interface SystemLogEntry {
  id: string;
  timestamp: string;
  source: 'SYSTEM' | 'SEMGREP' | 'AFL++' | 'GEMINI' | 'OLLAMA_LOCAL' | 'Z3_PROVER' | 'RED_TEAM' | 'BLOCKCHAIN' | 'PLAYBOOK' | 'UEBA' | 'MFA_AUTH' | 'VERTEX_AI' | 'AI_SYNTHESIS' | 'XAI_ENGINE' | 'CANARY_DEPLOY' | 'SOAR_PLAYBOOK';
  level: 'INFO' | 'WARN' | 'CRITICAL' | 'SUCCESS';
  message: string;
}

