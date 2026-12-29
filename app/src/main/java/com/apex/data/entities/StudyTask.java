package com.apex.data.entities;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "study_tasks")
public final class StudyTask {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "_id")
    private long id;
    @ColumnInfo(name = "title")
    private String title;
    @ColumnInfo(name = "due_at")
    private Long dueAtMillis;
    @ColumnInfo(name = "completed")
    private boolean completed;
    @ColumnInfo(name = "created_at")
    private long createdAtMillis;

    public StudyTask() {
        createdAtMillis = System.currentTimeMillis();
    }

    @Ignore
    public StudyTask(long id, String title, Long dueAtMillis, boolean completed) {
        this.id = id;
        this.title = title;
        this.dueAtMillis = dueAtMillis;
        this.completed = completed;
        this.createdAtMillis = System.currentTimeMillis();
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public Long getDueAtMillis() {
        return dueAtMillis;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setId(long id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDueAtMillis(Long dueAtMillis) {
        this.dueAtMillis = dueAtMillis;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public void setCreatedAtMillis(long createdAtMillis) {
        this.createdAtMillis = createdAtMillis;
    }
}
