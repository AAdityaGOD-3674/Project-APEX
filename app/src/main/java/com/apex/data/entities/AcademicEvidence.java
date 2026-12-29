package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "academic_evidence")
public class AcademicEvidence {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public Long conceptId;
    public Long subjectId;
    public Long chapterId;
    public String sessionId;
    public Long testId;
    public String evidenceType;
    public String sourceType;
    public String source;
    public String confidence;
    public String verificationStatus;
    public String evidenceSummary;
    public long capturedAtMillis;

    public AcademicEvidence() {
        capturedAtMillis = System.currentTimeMillis();
    }
}
