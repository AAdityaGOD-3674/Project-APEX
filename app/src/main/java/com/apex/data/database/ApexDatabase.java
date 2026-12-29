package com.apex.data.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public final class ApexDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "apex.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_TASKS = "study_tasks";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_DUE_AT = "due_at";
    public static final String COLUMN_COMPLETED = "completed";
    public static final String COLUMN_CREATED_AT = "created_at";

    public ApexDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE " + TABLE_TASKS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TITLE + " TEXT NOT NULL, "
                + COLUMN_DUE_AT + " INTEGER, "
                + COLUMN_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
                + COLUMN_CREATED_AT + " INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        throw new IllegalStateException("No database migration exists from "
                + oldVersion + " to " + newVersion);
    }
}
