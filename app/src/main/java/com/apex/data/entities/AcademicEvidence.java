package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "academic_evidence")
public class AcademicEvidence {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long conceptId;
    public String sourceType;
    public String confidence;
    public String evidenceSummary;
    public long capturedAtMillis;

    public AcademicEvidence() {
        capturedAtMillis = System.currentTimeMillis();
    }
}
