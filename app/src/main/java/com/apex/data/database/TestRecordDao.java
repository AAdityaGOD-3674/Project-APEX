package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.apex.data.entities.TestRecord;
import java.util.List;
@Dao public interface TestRecordDao {
    @Query("SELECT * FROM tests ORDER BY takenAtMillis DESC") List<TestRecord> getAll();
    @Query("SELECT * FROM tests WHERE subjectId = :subjectId ORDER BY takenAtMillis DESC") List<TestRecord> getForSubject(long subjectId);
    @Query("SELECT * FROM tests WHERE conceptId = :conceptId ORDER BY takenAtMillis DESC") List<TestRecord> getForConcept(long conceptId);
    @Query("SELECT * FROM tests WHERE id = :id LIMIT 1") TestRecord getById(long id);
    @Insert long insert(TestRecord test);
    @Update void update(TestRecord test);
}
