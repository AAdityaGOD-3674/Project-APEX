package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.MasteryHistory;
import java.util.List;
@Dao public interface MasteryHistoryDao {
    @Query("SELECT * FROM mastery_history WHERE conceptId = :conceptId ORDER BY recordedAtMillis DESC") List<MasteryHistory> getForConcept(long conceptId);
    @Insert long insert(MasteryHistory record);
}
