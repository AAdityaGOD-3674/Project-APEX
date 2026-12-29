package com.apex.veritas;

public final class LocalEvidenceClassifier implements AcademicEvidenceService {
    @Override
    public EvidenceResult classify(EvidenceRequest request) {
        if (request.independentVerification) {
            return new EvidenceResult(
                    EvidenceConfidence.HIGH,
                    "Independent verification is available.");
        }
        if (request.engagementConfirmed) {
            return new EvidenceResult(
                    EvidenceConfidence.MODERATE,
                    "Engagement was confirmed, but understanding is not independently verified.");
        }
        return new EvidenceResult(
                EvidenceConfidence.LOW,
                "Only activity or resource display is available; it does not demonstrate understanding.");
    }
}
