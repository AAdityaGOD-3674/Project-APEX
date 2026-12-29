package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.apex.data.entities.Concept;
import java.util.List;
@Dao public interface ConceptDao {
    @Query("SELECT * FROM concepts WHERE chapterId = :chapterId ORDER BY name") List<Concept> getForChapter(long chapterId);
    @Query("SELECT * FROM concepts ORDER BY name") List<Concept> getAll();
    @Query("SELECT * FROM concepts WHERE topicId = :topicId ORDER BY name") List<Concept> getForTopic(long topicId);
    @Query("SELECT COUNT(*) FROM concepts WHERE masteryStatus = :status") int countByMasteryStatus(String status);
    @Insert long insert(Concept concept);
    @Update void update(Concept concept);
    @Query("SELECT * FROM concepts WHERE id = :id LIMIT 1") Concept getById(long id);
}
