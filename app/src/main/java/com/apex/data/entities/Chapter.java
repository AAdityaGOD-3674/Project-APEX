package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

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
    public long createdAtMillis;

    public Chapter() {
        createdAtMillis = System.currentTimeMillis();
    }
}
