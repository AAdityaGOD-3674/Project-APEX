package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.Lecture;
import java.util.List;
@Dao public interface LectureDao {
    @Query("SELECT * FROM lectures ORDER BY createdAtMillis DESC") List<Lecture> getAll();
    @Insert long insert(Lecture lecture);
}
