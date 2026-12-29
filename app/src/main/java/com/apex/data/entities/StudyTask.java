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
    public Long subjectId;
    public Long chapterId;
    @ColumnInfo(defaultValue = "'NORMAL'")
    public String priority = "NORMAL";
    @ColumnInfo(defaultValue = "'STUDY'")
    public String taskType = "STUDY";
    @ColumnInfo(defaultValue = "0")
    public long estimatedDurationMillis;
    public Long actualCompletedAtMillis;
    public String associatedSessionId;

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

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public Long getChapterId() { return chapterId; }
    public void setChapterId(Long chapterId) { this.chapterId = chapterId; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }
    public long getEstimatedDurationMillis() { return estimatedDurationMillis; }
    public void setEstimatedDurationMillis(long duration) { estimatedDurationMillis = duration; }
    public Long getActualCompletedAtMillis() { return actualCompletedAtMillis; }
    public void setActualCompletedAtMillis(Long completedAt) { actualCompletedAtMillis = completedAt; }
    public String getAssociatedSessionId() { return associatedSessionId; }
    public void setAssociatedSessionId(String sessionId) { associatedSessionId = sessionId; }
}
