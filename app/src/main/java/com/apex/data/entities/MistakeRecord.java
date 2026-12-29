package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "mistake_records",
        indices = {@Index("testId"), @Index("chapterId")})
public class MistakeRecord {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long testId;
    public Long chapterId;
    public String category;
    public String notes;
    public long recordedAtMillis;

    public MistakeRecord() {
        recordedAtMillis = System.currentTimeMillis();
    }
}
