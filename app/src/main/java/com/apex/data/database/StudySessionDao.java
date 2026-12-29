package com.apex.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.apex.data.entities.StudySession;

import java.util.List;

@Dao
public interface StudySessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(StudySession session);

    @Update
    void update(StudySession session);

    @Query("SELECT * FROM study_sessions WHERE id = :id LIMIT 1")
    StudySession getById(String id);

    @Query("SELECT * FROM study_sessions WHERE state != 'COMPLETED' AND state != 'ENDED' ORDER BY startedAtMillis DESC LIMIT 1")
    StudySession getActiveSession();

    @Query("SELECT * FROM study_sessions WHERE endedAtMillis >= :dayStart AND endedAtMillis < :dayEnd AND completed = 1")
    List<StudySession> getCompletedInRange(long dayStart, long dayEnd);

    @Query("SELECT * FROM study_sessions WHERE endedAtMillis >= :start AND endedAtMillis < :end AND completed = 1")
    List<StudySession> getCompletedBetween(long start, long end);

    @Query("SELECT * FROM study_sessions ORDER BY startedAtMillis DESC LIMIT 30")
    List<StudySession> getRecent();

    @Query("SELECT * FROM study_sessions WHERE subjectId = :subjectId AND completed = 1 ORDER BY endedAtMillis DESC LIMIT 30")
    List<StudySession> getRecentForSubject(long subjectId);
}
