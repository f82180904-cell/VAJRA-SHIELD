import { TargetSystem, BlockchainBlock } from '../types';

export const TARGET_SYSTEMS: TargetSystem[] = [
  {
    id: 'scada-c2-grid',
    name: 'SCADA Substation Remote Terminal Unit (RTU)',
    codename: 'PROJECT-SUDARSHAN-GRID',
    category: 'Critical Defense Power & Command Grid',
    language: 'C (ANSI / MISRA-C Compliance)',
    cveId: 'CVE-2026-8812',
    cweId: 'CWE-120: Classic Buffer Overflow via Unbounded Copy',
    cvssScore: 9.8,
    severity: 'CRITICAL',
    description: 'Unchecked telemetry packet deserialization in IEC-60870-5-104 defense protocol parser allows remote unauthenticated memory corruption and RCE.',
    vulnerableLines: [14, 15, 16, 17, 18],
    patchedLines: [14, 15, 16, 17, 18, 19, 20, 21, 22, 23],
    vulnerableCode: `/* [VULNERABLE] Tactical SCADA Telemetry Frame Deserializer */
#include <stdint.h>
#include <string.h>
#include <stdlib.h>

#define MAX_PAYLOAD_LEN 256
#define AUTH_KEY_SIZE 32

typedef struct {
    uint16_t opcode;
    uint32_t payload_len;
    char payload_data[MAX_PAYLOAD_LEN];
} TelemetryFrame;

int parse_tactical_packet(const uint8_t *raw_buf, size_t raw_len, TelemetryFrame *out_frame) {
    if (!raw_buf || raw_len < 6) return -1;

    out_frame->opcode = *(uint16_t*)(raw_buf);
    out_frame->payload_len = *(uint32_t*)(raw_buf + 2);

    /* VULNERABILITY (CWE-120): Unbounded memory copy without validating out_frame->payload_len */
    /* An attacker sends payload_len = 0xFFFFFFFF causing stack buffer overflow & ROP overwrite */
    memcpy(out_frame->payload_data, raw_buf + 6, out_frame->payload_len);

    return 0; // Stack canary smashed if payload_len > MAX_PAYLOAD_LEN
}`,
    patchedCode: `/* [AUTONOMOUS AI-KAVACH PATCH v3.0] Verified Memory-Safe Deserializer */
#include <stdint.h>
#include <string.h>
#include <stdlib.h>
#include <stdbool.h>

#define MAX_PAYLOAD_LEN 256
#define AUTH_KEY_SIZE 32

typedef struct {
    uint16_t opcode;
    uint32_t payload_len;
    char payload_data[MAX_PAYLOAD_LEN];
} TelemetryFrame;

int parse_tactical_packet(const uint8_t *raw_buf, size_t raw_len, TelemetryFrame *out_frame) {
    if (!raw_buf || raw_len < 6 || !out_frame) return -1;

    out_frame->opcode = *(uint16_t*)(raw_buf);
    uint32_t declared_len = *(uint32_t*)(raw_buf + 2);

    /* FORMAL INVARIANT [Z3-PROVED]: Safe bounds & integer overflow check */
    size_t available_bytes = raw_len - 6;
    if (declared_len > MAX_PAYLOAD_LEN || (size_t)declared_len > available_bytes) {
        /* Reject malicious overflow attempt & log security anomaly */
        return -2; // STATUS_BUFFER_OVERFLOW_BLOCKED
    }

    out_frame->payload_len = declared_len;
    memcpy(out_frame->payload_data, raw_buf + 6, declared_len);

    /* Zero-out remnant buffer slice to prevent memory leakage */
    memset(out_frame->payload_data + declared_len, 0, MAX_PAYLOAD_LEN - declared_len);
    return 0; // Formally proven free from memory overruns
}`
  },
  {
    id: 'aegis-radar-relay',
    name: 'Phased Array Radar Target Tracking Core',
    codename: 'PROJECT-TRISHUL-RADAR',
    category: 'Air Defense & Missile Interceptor Sensor Matrix',
    language: 'C++20 (Embedded Real-Time)',
    cveId: 'CVE-2026-7491',
    cweId: 'CWE-190: Integer Overflow leading to Out-of-Bounds Write',
    cvssScore: 9.1,
    severity: 'CRITICAL',
    description: 'Track coordinate buffer index calculation wraps around on high-density hypersonic target swarms, causing heap memory corruption.',
    vulnerableLines: [12, 13, 14, 15],
    patchedLines: [12, 13, 14, 15, 16, 17, 18, 19],
    vulnerableCode: `/* [VULNERABLE] Radar Target Vector Processing Routine */
#include <vector>
#include <cstdint>

struct RadarTrack {
    uint32_t track_id;
    float azimuth;
    float elevation;
};

void update_target_matrix(RadarTrack* buffer, uint32_t base_count, uint32_t incoming_delta) {
    // VULNERABILITY (CWE-190): Integer overflow in allocation size
    uint32_t total_alloc = (base_count + incoming_delta) * sizeof(RadarTrack);
    
    // Attacker crafts incoming_delta such that (base_count + incoming_delta) wraps to 0
    RadarTrack* new_alloc = (RadarTrack*)malloc(total_alloc);
    for (uint32_t i = 0; i < base_count + incoming_delta; ++i) {
        new_alloc[i] = buffer[i]; // Heap corruption when writing past undersized buffer
    }
}`,
    patchedCode: `/* [AUTONOMOUS AI-KAVACH PATCH v3.0] Verified Overflow-Proof Matrix Allocator */
#include <vector>
#include <cstdint>
#include <limits>
#include <stdexcept>

struct RadarTrack {
    uint32_t track_id;
    float azimuth;
    float elevation;
};

bool update_target_matrix(RadarTrack* buffer, uint32_t base_count, uint32_t incoming_delta, RadarTrack** out_ptr) {
    if (!buffer || !out_ptr) return false;

    // FORMAL INVARIANT [Z3-PROVED]: Safe addition with saturation guard
    if (incoming_delta > (std::numeric_limits<uint32_t>::max() - base_count)) {
        return false; // Integer overflow rejected
    }

    uint64_t total_count = (uint64_t)base_count + incoming_delta;
    if (total_count > 100000) return false; // Enforce maximum target matrix capacity

    RadarTrack* new_alloc = (RadarTrack*)calloc(total_count, sizeof(RadarTrack));
    if (!new_alloc) return false;

    for (uint64_t i = 0; i < (uint64_t)base_count; ++i) {
        new_alloc[i] = buffer[i];
    }
    *out_ptr = new_alloc;
    return true; // Formally verified heap safe
}`
  },
  {
    id: 'uav-swarm-crypto',
    name: 'Tactical UAV Swarm Mesh Encryptor',
    codename: 'PROJECT-GARUDA-UAV',
    category: 'Autonomous Aerial Swarm Ad-Hoc Network',
    language: 'C (Embedded Arm Cortex-M7)',
    cveId: 'CVE-2026-6104',
    cweId: 'CWE-416: Use After Free in Swarm Session De-allocation',
    cvssScore: 8.8,
    severity: 'HIGH',
    description: 'Mesh node key renegotiation race condition frees cryptographic session descriptor while packet handler holds raw pointer.',
    vulnerableLines: [10, 11, 12, 13],
    patchedLines: [10, 11, 12, 13, 14, 15, 16],
    vulnerableCode: `/* [VULNERABLE] Swarm Mesh Cryptographic Key Exchanger */
#include <stdlib.h>
#include <stdint.h>

typedef struct {
    uint8_t aes_key[32];
    uint32_t session_id;
} CryptoSession;

void terminate_session(CryptoSession *session) {
    free(session);
    // VULNERABILITY (CWE-416): Pointer is not zeroed out, leading to Use-After-Free
}

void forward_swarm_telemetry(CryptoSession *session, const uint8_t *data, size_t len) {
    // Malicious node triggers session renegotiation then immediately dispatches frame
    if (session) {
        encrypt_payload(session->aes_key, data, len); // Dangling pointer access
    }
}`,
    patchedCode: `/* [AUTONOMOUS AI-KAVACH PATCH v3.0] Memory-Sanitized Session Lifecycle */
#include <stdlib.h>
#include <stdint.h>
#include <string.h>

typedef struct {
    uint8_t aes_key[32];
    uint32_t session_id;
    uint32_t ref_count;
} CryptoSession;

void terminate_session(CryptoSession **session_pptr) {
    if (!session_pptr || !(*session_pptr)) return;
    
    CryptoSession *s = *session_pptr;
    // FORMAL INVARIANT [Z3-PROVED]: Cryptographic zeroization before free
    memset(s->aes_key, 0, sizeof(s->aes_key));
    free(s);
    *session_pptr = NULL; // Explicit nullification eliminates Use-After-Free
}

void forward_swarm_telemetry(CryptoSession *session, const uint8_t *data, size_t len) {
    if (!session) return;
    encrypt_payload(session->aes_key, data, len);
}`
  }
];

export const INITIAL_BLOCKCHAIN_LEDGER: BlockchainBlock[] = [
  {
    blockNumber: 14890,
    blockHash: '0x7c9b8823a1f90e442d8819efaa392bc194a02c842881fa49c7198a2e4827d091',
    previousHash: '0x3a4b9129e81b23908ff9a7c0018b8241e3d09a1288c34f9a01884e1b827ac419',
    patchHashSha256: '9f8b4a2e1d0c3e5b7a9f8b4a2e1d0c3e5b7a9f8b4a2e1d0c3e5b7a9f8b4a2e1d',
    actionType: 'AUTONOMOUS_PATCH_DEPLOY',
    targetSystem: 'C2 Tactical Encryption Gate',
    cveId: 'CVE-2026-3011',
    committerRole: 'Commander (HQ-CYBER-DELHI)',
    committerSignature: 'SIG_ED25519_MIL_HQ_8829_AUTHENTICATED',
    timestamp: '2026-08-30 19:42:15 UTC',
    vertexAiDeploymentId: 'vertex-c2-prod-node-01',
    clusterEndpoint: 'k8s://10.240.11.4:6443/namespaces/defense-core',
    verificationAuditState: 'Z3_FORMAL_PROVED | AFL_0_CRASH | BLOCKCHAIN_SEALED',
    status: 'DEPLOYED'
  },
  {
    blockNumber: 14889,
    blockHash: '0x3a4b9129e81b23908ff9a7c0018b8241e3d09a1288c34f9a01884e1b827ac419',
    previousHash: '0x1e889a77c44d01b92e8877112001aa88ef7733221990bcdd887711aa44552211',
    patchHashSha256: '4c8e11a9f002bc45d781290bb341e8821990ae77112233445566778899aabbcc',
    actionType: 'AUTONOMOUS_PATCH_DEPLOY',
    targetSystem: 'Naval Sonar Acoustic Classifier',
    cveId: 'CVE-2026-1940',
    committerRole: 'Security Analyst (CERT-IN-MIL)',
    committerSignature: 'SIG_ED25519_ANALYST_0442_VERIFIED',
    timestamp: '2026-08-30 18:15:02 UTC',
    vertexAiDeploymentId: 'vertex-sonar-node-03',
    clusterEndpoint: 'k8s://10.240.14.8:6443/namespaces/naval-ops',
    verificationAuditState: 'Z3_FORMAL_PROVED | AFL_0_CRASH | BLOCKCHAIN_SEALED',
    status: 'DEPLOYED'
  }
];
