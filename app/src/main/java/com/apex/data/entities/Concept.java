package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.ColumnInfo;
import androidx.room.PrimaryKey;

@Entity(tableName = "concepts")
public class Concept {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long chapterId;
    public Long topicId;
    public String name;
    public long updatedAtMillis;
    @ColumnInfo(defaultValue = "'UNASSESSED'")
    public String masteryStatus;
    @ColumnInfo(defaultValue = "'UNASSESSED'")
    public String understandingStatus;
    public Long lastRevisionAtMillis;

    public Concept() {
        updatedAtMillis = System.currentTimeMillis();
        masteryStatus = "UNASSESSED";
        understandingStatus = "UNASSESSED";
    }
}
