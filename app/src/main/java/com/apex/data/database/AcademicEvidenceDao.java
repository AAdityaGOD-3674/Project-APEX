package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.AcademicEvidence;
import java.util.List;
@Dao public interface AcademicEvidenceDao {
    @Query("SELECT * FROM academic_evidence ORDER BY capturedAtMillis DESC") List<AcademicEvidence> getAll();
    @Insert long insert(AcademicEvidence evidence);
}
