package com.apex.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.apex.data.entities.MistakeRecord;

import java.util.List;

@Dao
public interface MistakeRecordDao {
    @Insert
    long insert(MistakeRecord record);

    @Query("SELECT * FROM mistake_records ORDER BY recordedAtMillis DESC")
    List<MistakeRecord> getAll();

    @Query("SELECT category, COUNT(*) AS count FROM mistake_records GROUP BY category ORDER BY count DESC")
    List<MistakeCount> getCountsByCategory();

    final class MistakeCount {
        public String category;
        public int count;
    }
}
