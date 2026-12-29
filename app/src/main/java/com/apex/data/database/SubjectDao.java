package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.Subject;
import java.util.List;
@Dao public interface SubjectDao {
    @Query("SELECT * FROM subjects ORDER BY name") List<Subject> getAll();
    @Insert long insert(Subject subject);
}
