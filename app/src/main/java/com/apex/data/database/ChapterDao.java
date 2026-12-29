package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.Chapter;
import java.util.List;
@Dao public interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE subjectId = :subjectId ORDER BY name") List<Chapter> getForSubject(long subjectId);
    @Insert long insert(Chapter chapter);
}
