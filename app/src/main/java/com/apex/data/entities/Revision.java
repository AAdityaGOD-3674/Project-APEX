package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "revisions")
public class Revision {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long chapterId;
    public long scheduledAtMillis;
    public long completedAtMillis;
    public String status;

    public Revision() {
    }
}
