package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tests")
public class TestRecord {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long subjectId;
    public String title;
    public double scorePercent;
    public long takenAtMillis;
    public long createdAtMillis;

    public TestRecord() {
        createdAtMillis = System.currentTimeMillis();
    }
}
