package com.apex.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.apex.data.entities.Distraction;

@Dao
public interface DistractionDao {
    @Insert
    void insert(Distraction distraction);

    @Query("SELECT COUNT(*) FROM distractions WHERE sessionId = :sessionId")
    int countForSession(String sessionId);
}
