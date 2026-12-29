package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.Concept;
import java.util.List;
@Dao public interface ConceptDao {
    @Query("SELECT * FROM concepts WHERE chapterId = :chapterId ORDER BY name") List<Concept> getForChapter(long chapterId);
    @Insert long insert(Concept concept);
}
