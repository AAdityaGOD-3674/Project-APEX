package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "study_sessions")
public class StudySession {
    @PrimaryKey
    @NonNull
    public String id;
    public Long subjectId;
    public Long chapterId;
    public String activityDescription;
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
