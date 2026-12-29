package com.apex.data.entities;

import androidx.room.Entity;
import androidx.room.Index;

@Entity(tableName = "test_chapter_cross_ref",
        primaryKeys = {"testId", "chapterId"},
        indices = {@Index("testId"), @Index("chapterId")})
public class TestChapterCrossRef {
    public long testId;
    public long chapterId;

    public TestChapterCrossRef(long testId, long chapterId) {
        this.testId = testId;
        this.chapterId = chapterId;
    }
}
