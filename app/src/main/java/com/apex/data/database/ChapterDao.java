package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.Delete;
import com.apex.data.entities.Chapter;
import java.util.List;
@Dao public interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE subjectId = :subjectId ORDER BY name") List<Chapter> getForSubject(long subjectId);
    @Query("SELECT * FROM chapters ORDER BY name") List<Chapter> getAll();
    @Query("SELECT * FROM chapters WHERE id = :id LIMIT 1") Chapter getById(long id);
    @Insert long insert(Chapter chapter);
    @Update void update(Chapter chapter);
    @Delete void delete(Chapter chapter);
}
