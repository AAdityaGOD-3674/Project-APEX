package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "subjects")
public class Subject {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;
    public int examWeight;
    public long createdAtMillis;

    public Subject() {
        createdAtMillis = System.currentTimeMillis();
    }
}
