package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "verification_records")
public class VerificationRecord {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long evidenceId;
    public String verificationMethod;
    public String result;
    public String confidence;
    public long verifiedAtMillis;

    public VerificationRecord() {
        verifiedAtMillis = System.currentTimeMillis();
    }
}
