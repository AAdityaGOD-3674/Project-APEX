package com.apex.data.repositories;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.apex.data.database.ApexDatabase;
import com.apex.data.entities.StudyTask;

import java.util.ArrayList;
import java.util.List;

public final class TaskRepository implements AutoCloseable {
    private final ApexDatabase databaseHelper;

    public TaskRepository(Context context) {
        databaseHelper = new ApexDatabase(context.getApplicationContext());
    }

    public List<StudyTask> getAllTasks() {
        SQLiteDatabase database = databaseHelper.getReadableDatabase();
        List<StudyTask> tasks = new ArrayList<>();
        String order = ApexDatabase.COLUMN_COMPLETED + " ASC, "
                + ApexDatabase.COLUMN_DUE_AT + " IS NULL ASC, "
                + ApexDatabase.COLUMN_DUE_AT + " ASC, "
                + ApexDatabase.COLUMN_CREATED_AT + " DESC";

        try (Cursor cursor = database.query(
                ApexDatabase.TABLE_TASKS,
                null,
                null,
                null,
                null,
                null,
                order)) {
            int idColumn = cursor.getColumnIndexOrThrow(ApexDatabase.COLUMN_ID);
            int titleColumn = cursor.getColumnIndexOrThrow(ApexDatabase.COLUMN_TITLE);
            int dueColumn = cursor.getColumnIndexOrThrow(ApexDatabase.COLUMN_DUE_AT);
            int completedColumn = cursor.getColumnIndexOrThrow(ApexDatabase.COLUMN_COMPLETED);

            while (cursor.moveToNext()) {
                Long dueAt = cursor.isNull(dueColumn) ? null : cursor.getLong(dueColumn);
                tasks.add(new StudyTask(
                        cursor.getLong(idColumn),
                        cursor.getString(titleColumn),
                        dueAt,
                        cursor.getInt(completedColumn) != 0));
            }
        }
        return tasks;
    }

    public long addTask(String title, Long dueAtMillis) {
        ContentValues values = new ContentValues();
        values.put(ApexDatabase.COLUMN_TITLE, title);
        if (dueAtMillis == null) {
            values.putNull(ApexDatabase.COLUMN_DUE_AT);
        } else {
            values.put(ApexDatabase.COLUMN_DUE_AT, dueAtMillis);
        }
        values.put(ApexDatabase.COLUMN_COMPLETED, 0);
        values.put(ApexDatabase.COLUMN_CREATED_AT, System.currentTimeMillis());
        return databaseHelper.getWritableDatabase().insertOrThrow(
                ApexDatabase.TABLE_TASKS, null, values);
    }

    public void setCompleted(long taskId, boolean completed) {
        ContentValues values = new ContentValues();
        values.put(ApexDatabase.COLUMN_COMPLETED, completed ? 1 : 0);
        int updated = databaseHelper.getWritableDatabase().update(
                ApexDatabase.TABLE_TASKS,
                values,
                ApexDatabase.COLUMN_ID + " = ?",
                new String[]{Long.toString(taskId)});
        if (updated != 1) {
            throw new IllegalStateException("The selected study task no longer exists");
        }
    }

    public void deleteTask(long taskId) {
        int deleted = databaseHelper.getWritableDatabase().delete(
                ApexDatabase.TABLE_TASKS,
                ApexDatabase.COLUMN_ID + " = ?",
                new String[]{Long.toString(taskId)});
        if (deleted != 1) {
            throw new IllegalStateException("The selected study task no longer exists");
        }
    }

    @Override
    public void close() {
        databaseHelper.close();
    }
}
