package com.apex.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.apex.data.entities.StudyTask;

import java.util.List;

@Dao
public interface StudyTaskDao {
    @Query("SELECT * FROM study_tasks ORDER BY completed ASC, due_at IS NULL ASC, due_at ASC, created_at DESC")
    List<StudyTask> getAll();

    @Insert
    long insert(StudyTask task);

    @Update
    void update(StudyTask task);

    @Query("SELECT * FROM study_tasks WHERE _id = :id LIMIT 1")
    StudyTask getById(long id);

    @Query("DELETE FROM study_tasks WHERE _id = :id")
    int deleteById(long id);
}
