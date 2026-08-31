export interface PresentationSlide {
  id: number;
  number: string;
  title: string;
  subtitle: string;
  tag: string;
  accent: 'red' | 'amber' | 'emerald' | 'cyan' | 'blue';
  keyHighlights: Array<{
    heading: string;
    description: string;
    stat?: string;
  }>;
  bulletPoints: string[];
  takeaway: string;
}

export const PRESENTATION_SLIDES: PresentationSlide[] = [
  {
    id: 1,
    number: "01",
    title: "Problem Definition & Strategic Defense Mandate",
    subtitle: "Autonomous Threat Remediation for Indian Armed Forces Command Infrastructure",
    tag: "TACTICAL IMPERATIVE",
    accent: "red",
    keyHighlights: [
      {
        heading: "Critical Defense Exposure",
        description: "Zero-day memory corruption (CWE-120/190) in military SCADA grids, C2 tactical relays, naval sonar, and air defense radar arrays.",
        stat: "Zero-Day Window: 18+ Days Average"
      },
      {
        heading: "Human Cognitive Bottleneck",
        description: "Traditional manual patch engineering requires 200+ engineering hours per CVE, leaving weaponized vectors open to adversaries.",
        stat: "Manual Patch Cycle: >340 Hours"
      },
      {
        heading: "Air-Gapped & Zero-Trust Mandate",
        description: "Military infrastructure demands strict offline operation with Zero Trust step-up MFA and deterministic local inference.",
        stat: "100% Air-Gapped Ready"
      }
    ],
    bulletPoints: [
      "Modern cyber warfare targets embedded real-time defense operating systems where a single buffer overflow can disable regional radar arrays or power sub-stations.",
      "Manual patching cycles are too slow to counter automated weaponized nation-state exploits.",
      "Vajra-Shield v3.0 introduces an autonomous cyber-reasoning loop that detects, generates, mathematically proves, and deploys patches within 120 seconds."
    ],
    takeaway: "Military systems cannot tolerate weeks of vulnerability exposure; cyber defense must be autonomous, mathematically verified, air-gapped, and instant."
  },
  {
    id: 2,
    number: "02",
    title: "End-to-End Autonomous Pipeline Architecture",
    subtitle: "From Zero-Day Discovery to Zero-Downtime Microservice Rollout",
    tag: "SYSTEM ARCHITECTURE",
    accent: "cyan",
    keyHighlights: [
      {
        heading: "1. Dual-Engine Discovery",
        description: "Parallel Semgrep AST analysis and AFL++ memory fuzzer with AddressSanitizer crash extraction.",
        stat: "42K+ exec/sec"
      },
      {
        heading: "2. Reasoning & Formal Proof",
        description: "Ollama/vLLM Local Defense Engine or Gemini API coupled with Z3 SMT-LIB First-Order Logic verification.",
        stat: "100% Bound Proof"
      },
      {
        heading: "3. Adversarial Red-Team Gate",
        description: "Automated replay of 50,000 fuzzed ROP/Heap exploit payloads against candidate binary.",
        stat: "0 Crash Tolerance"
      }
    ],
    bulletPoints: [
      "Vulnerability Gateway ingests telemetry crash dumps (SIGSEGV/SEGV_MAPERR) alongside source code.",
      "Intelligence Core generates memory-safe drop-in replacements with strict boundary invariants.",
      "Z3 Theorem Prover proves the absence of buffer overflow before any code touches compilation.",
      "Adversarial Gate simulates live Red-Team attack vectors to ensure zero regression."
    ],
    takeaway: "A closed-loop cyber-reasoning pipeline transforms defense systems into self-healing autonomous fortresses."
  },
  {
    id: 3,
    number: "03",
    title: "Zero Trust, UEBA & SOAR Playbooks",
    subtitle: "Defense-Grade Access Controls and Autonomous Incident Response",
    tag: "ZERO TRUST & SOAR",
    accent: "blue",
    keyHighlights: [
      {
        heading: "Zero-Trust Step-Up MFA",
        description: "Sensitive actions (Patch Deployment, Emergency Halt, Code Rollback) guarded by TOTP RFC 6238 and FIPS 140-2 Hardware Keys.",
        stat: "Zero-Trust Enforced"
      },
      {
        heading: "UEBA Insider Threat ML",
        description: "Isolation Forest ensemble analyzing telemetry for abnormal login hours, egress spikes, and privilege escalations.",
        stat: "78.4 Anomaly Score Trigger"
      },
      {
        heading: "Automated SOAR Playbooks",
        description: "One-click / autonomous Ansible playbooks for Subnet Air-Gap Isolation, IPTables Flush, and HMAC Key Rotation.",
        stat: "<120ms Execution"
      }
    ],
    bulletPoints: [
      "Zero Trust MFA Modal guards all destructive operations, preventing unauthorized rogue execution.",
      "UEBA continuously scores military operator accounts and network nodes, auto-flagging insider risk.",
      "Automated Incident Response Playbooks execute hardened IPTables rules and BGP route withdrawals within milliseconds."
    ],
    takeaway: "Layered Zero Trust authorization and autonomous playbooks provide resilient containment against insider threats and zero-day breaches."
  },
  {
    id: 4,
    number: "04",
    title: "Hyperledger Fabric Blockchain Audit Trail",
    subtitle: "Immutable Cryptographic Proofs for CERT-IN & MoD Compliance",
    tag: "IMMUTABLE AUDIT",
    accent: "amber",
    keyHighlights: [
      {
        heading: "Hyperledger Fabric BFT",
        description: "Permissioned RAFT consensus across HQ Delhi, CERT-IN-MIL, and DRDO Cyber peer nodes.",
        stat: "3/3 Peers Synced"
      },
      {
        heading: "SHA-256 Digest Sealing",
        description: "Every patch source hash, fuzzer result, and commander signature is permanently sealed in chaincode.",
        stat: "Tamper-Proof Audit"
      },
      {
        heading: "Real-Time Chaincode Verification",
        description: "Interactive 'Verify Block Hash' tool verifies peer state against local memory with cryptographic confirmation.",
        stat: "100% Cryptographic Proof"
      }
    ],
    bulletPoints: [
      "Mathematical Certainty: Z3 Theorem Prover validates that the synthesized patch contains no arithmetic overflow, no buffer overrun, and zero memory leaks.",
      "Chaincode Validation: Chaincode v3.2 enforces peer endorsement policies on the `military-ops-secure-channel`.",
      "Compliance: Fulfills strict Indian Ministry of Defence (MoD) and CERT-IN digital forensics requirements."
    ],
    takeaway: "Vajra-Shield delivers defense-grade trust by replacing probabilistic AI guesswork with mathematical proofs and immutable audit records."
  },
  {
    id: 5,
    number: "05",
    title: "Air-Gapped Operation & Strategic Defense Supremacy",
    subtitle: "Measurable Results in Autonomous National Defense Cyber-Readiness",
    tag: "OPERATIONAL SUPREMACY",
    accent: "emerald",
    keyHighlights: [
      {
        heading: "MTTR Reduction",
        description: "Mean Time To Remediate (MTTR) dropped from 18 days to under 90 seconds.",
        stat: "99.98% MTTR Reduction"
      },
      {
        heading: "100% Air-Gapped Mode",
        description: "Seamless fallback to local YARA/Sigma rules and embedded Ollama/vLLM neural models when severed from cloud feeds.",
        stat: "Offline Autonomous"
      },
      {
        heading: "Operational Readiness",
        description: "Zero downtime hot-swap deployment to mission-critical SCADA and C2 Kubernetes clusters.",
        stat: "0.00s Grid Downtime"
      }
    ],
    bulletPoints: [
      "Live demonstrations prove full autonomous loop: AFL++ detection -> Local/Gemini synthesis -> Z3 validation -> Red-team test -> Blockchain sealing.",
      "The Readiness Score engine dynamically weights Z3 Proof (40%), Fuzz pass rate (30%), and Regression tests (30%) before enabling deployment.",
      "Tactical Emergency Halt switch provides instantaneous fail-safe air-gapped rollback to last verified safe commit."
    ],
    takeaway: "Vajra-Shield v3.0 establishes technological cyber-supremacy and unbreakable self-healing defense shields for national security."
  }
];
