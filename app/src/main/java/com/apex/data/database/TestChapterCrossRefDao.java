package com.apex.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.apex.data.entities.TestChapterCrossRef;

import java.util.List;

@Dao
public interface TestChapterCrossRefDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(TestChapterCrossRef crossRef);

    @Query("SELECT chapterId FROM test_chapter_cross_ref WHERE testId = :testId")
    List<Long> getChaptersForTest(long testId);

    @Query("SELECT testId FROM test_chapter_cross_ref WHERE chapterId = :chapterId")
    List<Long> getTestsForChapter(long chapterId);
}
