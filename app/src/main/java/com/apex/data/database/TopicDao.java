package com.apex.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.apex.data.entities.Topic;

import java.util.List;

@Dao
public interface TopicDao {
    @Query("SELECT * FROM topics WHERE chapterId = :chapterId ORDER BY sortOrder, name")
    List<Topic> getForChapter(long chapterId);

    @Insert
    long insert(Topic topic);

    @Update
    void update(Topic topic);

    @Query("SELECT * FROM topics WHERE id = :id LIMIT 1")
    Topic getById(long id);
}
