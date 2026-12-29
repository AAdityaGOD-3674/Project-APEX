package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "concepts")
public class Concept {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long chapterId;
    public String name;
    public long updatedAtMillis;

    public Concept() {
        updatedAtMillis = System.currentTimeMillis();
    }
}
