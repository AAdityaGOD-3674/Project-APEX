package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

@Entity(tableName = "chapters",
        foreignKeys = @ForeignKey(entity = Subject.class, parentColumns = "id",
                childColumns = "subjectId", onDelete = ForeignKey.CASCADE),
        indices = @Index("subjectId"))
public class Chapter {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long subjectId;
    public String name;
    public int difficulty;
    public int importance;
    @ColumnInfo(defaultValue = "'NOT_STARTED'")
    public String syllabusStatus;
    @ColumnInfo(defaultValue = "'UNASSESSED'")
    public String understandingStatus;
    public long createdAtMillis;

    public Chapter() {
        createdAtMillis = System.currentTimeMillis();
        syllabusStatus = "NOT_STARTED";
        understandingStatus = "UNASSESSED";
    }
}
