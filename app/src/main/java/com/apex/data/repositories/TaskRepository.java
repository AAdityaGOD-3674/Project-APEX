package com.apex.data.repositories;

import android.content.Context;

import com.apex.data.database.ApexDatabase;
import com.apex.data.entities.StudyTask;

import java.util.List;

public final class TaskRepository implements AutoCloseable {
    private final ApexDatabase database;

    public TaskRepository(Context context) {
        database = ApexDatabase.getInstance(context);
    }

    public List<StudyTask> getAllTasks() {
        return database.studyTaskDao().getAll();
    }

    public long addTask(String title, Long dueAtMillis) {
        StudyTask task = new StudyTask();
        task.setTitle(title);
        task.setDueAtMillis(dueAtMillis);
        task.setCompleted(false);
        return database.studyTaskDao().insert(task);
    }

    public void setCompleted(long taskId, boolean completed) {
        StudyTask task = database.studyTaskDao().getById(taskId);
        if (task == null) {
            throw new IllegalStateException("The selected study task no longer exists");
        }
        task.setCompleted(completed);
        database.studyTaskDao().update(task);
    }

    public void deleteTask(long taskId) {
        int deleted = database.studyTaskDao().deleteById(taskId);
        if (deleted != 1) {
            throw new IllegalStateException("The selected study task no longer exists");
        }
    }

    @Override
    public void close() {
        // The Room singleton is shared by the application and other repositories.
    }
}
