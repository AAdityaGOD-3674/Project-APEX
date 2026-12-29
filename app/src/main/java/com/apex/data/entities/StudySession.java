package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "study_sessions")
public class StudySession {
    @PrimaryKey
    public String id;
    public long startedAtMillis;
    public long activeElapsedMillis;
    public long pausedElapsedMillis;
    public long endedAtMillis;
    public int plannedDurationMillis;
    public String profile;
    public String state;
    public int interruptionCount;
    public boolean completed;

    public StudySession() {
    }
}
