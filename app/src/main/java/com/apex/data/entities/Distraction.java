package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "distractions")
public class Distraction {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String sessionId;
    public long timestampMillis;
    public String packageName;
    public String disposition;

    public Distraction() {
    }
}
