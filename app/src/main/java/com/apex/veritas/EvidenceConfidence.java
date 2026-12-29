package com.apex.veritas;

public enum EvidenceConfidence {
    LOW("LOW"),
    MODERATE("MODERATE"),
    HIGH("HIGH");

    private final String storedName;

    EvidenceConfidence(String storedName) {
        this.storedName = storedName;
    }

    public String storedName() {
        return storedName;
    }
}
