package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

@Entity(tableName = "tests")
public class TestRecord {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long subjectId;
    public Long conceptId;
    public String title;
    public Double scorePercent;
    public long takenAtMillis;
    public long createdAtMillis;
    public String examinationType;
    @ColumnInfo(defaultValue = "0")
    public double maximumMarks;
    public Double marksObtained;
    public Double accuracyPercent;
    public Long durationMillis;
    @ColumnInfo(defaultValue = "0")
    public boolean independentlyVerified;

    public TestRecord() {
        createdAtMillis = System.currentTimeMillis();
    }
}
