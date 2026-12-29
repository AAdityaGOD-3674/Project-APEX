package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.TestRecord;
import java.util.List;
@Dao public interface TestRecordDao {
    @Query("SELECT * FROM tests ORDER BY takenAtMillis DESC") List<TestRecord> getAll();
    @Insert long insert(TestRecord test);
}
