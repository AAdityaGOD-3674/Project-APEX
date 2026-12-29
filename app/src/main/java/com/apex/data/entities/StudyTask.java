package com.apex.data.entities;

public final class StudyTask {
    private final long id;
    private final String title;
    private final Long dueAtMillis;
    private final boolean completed;

    public StudyTask(long id, String title, Long dueAtMillis, boolean completed) {
        this.id = id;
        this.title = title;
        this.dueAtMillis = dueAtMillis;
        this.completed = completed;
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
}
