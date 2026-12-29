package com.apex.veritas;

public interface AcademicEvidenceService {
    EvidenceResult classify(EvidenceRequest request);

    final class EvidenceRequest {
        public final String sourceType;
        public final boolean independentVerification;
        public final boolean engagementConfirmed;

        public EvidenceRequest(String sourceType, boolean independentVerification,
                               boolean engagementConfirmed) {
            this.sourceType = sourceType;
            this.independentVerification = independentVerification;
            this.engagementConfirmed = engagementConfirmed;
        }
    }

    final class EvidenceResult {
        public final EvidenceConfidence confidence;
        public final String reason;

        public EvidenceResult(EvidenceConfidence confidence, String reason) {
            this.confidence = confidence;
            this.reason = reason;
        }
    }
}
