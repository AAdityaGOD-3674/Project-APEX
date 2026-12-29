package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.VerificationRecord;
import java.util.List;
@Dao public interface VerificationRecordDao {
    @Query("SELECT * FROM verification_records WHERE evidenceId = :evidenceId ORDER BY verifiedAtMillis DESC") List<VerificationRecord> getForEvidence(long evidenceId);
    @Insert long insert(VerificationRecord record);
}
