package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "mastery_history")
public class MasteryHistory {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long conceptId;
    public double masteryValue;
    public String evidenceBasis;
    public long recordedAtMillis;

    public MasteryHistory() {
        recordedAtMillis = System.currentTimeMillis();
    }
}
