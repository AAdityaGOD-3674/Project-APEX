package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "lectures")
public class Lecture {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long chapterId;
    public String title;
    public String sourceUri;
    public long durationMillis;
    public String transcriptStatus;
    public long createdAtMillis;

    public Lecture() {
        createdAtMillis = System.currentTimeMillis();
    }
}
