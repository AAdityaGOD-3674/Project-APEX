package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "topics",
        foreignKeys = @ForeignKey(entity = Chapter.class, parentColumns = "id",
                childColumns = "chapterId", onDelete = ForeignKey.CASCADE),
        indices = @Index("chapterId"))
public class Topic {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long chapterId;
    public String name;
    public int sortOrder;
    public long createdAtMillis;

    public Topic() {
        createdAtMillis = System.currentTimeMillis();
    }
}
