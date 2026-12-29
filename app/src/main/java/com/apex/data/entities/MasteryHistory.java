package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;

@Entity(tableName = "mastery_history")
public class MasteryHistory {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long conceptId;
    public Double masteryValue;
    public String evidenceBasis;
    @ColumnInfo(defaultValue = "'UNASSESSED'")
    public String masteryStatus;
    @ColumnInfo(defaultValue = "0")
    public int reliableAssessmentCount;
    public long recordedAtMillis;

    public MasteryHistory() {
        recordedAtMillis = System.currentTimeMillis();
    }
}
