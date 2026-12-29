package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.Revision;
import java.util.List;
@Dao public interface RevisionDao {
    @Query("SELECT * FROM revisions ORDER BY scheduledAtMillis") List<Revision> getAll();
    @Query("SELECT COUNT(*) FROM revisions WHERE status = 'COMPLETED'") int countCompleted();
    @Query("SELECT COUNT(*) FROM revisions WHERE chapterId = :chapterId AND status = 'COMPLETED'")
    int countCompletedForChapter(long chapterId);
    @Insert long insert(Revision revision);
}
