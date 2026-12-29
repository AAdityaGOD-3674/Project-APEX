package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.room.Delete;
import com.apex.data.entities.Subject;
import java.util.List;
@Dao public interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name") List<Subject> getAll();
    @Insert long insert(Subject subject);
    @Update void update(Subject subject);
    @Delete void delete(Subject subject);
    @Query("SELECT * FROM subjects WHERE id = :id LIMIT 1") Subject getById(long id);
    @Query("SELECT * FROM subjects WHERE lower(name) = lower(:name) LIMIT 1") Subject getByName(String name);
}
