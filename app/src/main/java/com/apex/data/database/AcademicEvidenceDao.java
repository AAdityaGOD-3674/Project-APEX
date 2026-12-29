package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.apex.data.entities.AcademicEvidence;
import java.util.List;
@Dao public interface AcademicEvidenceDao {
    @Query("SELECT * FROM academic_evidence ORDER BY capturedAtMillis DESC") List<AcademicEvidence> getAll();
    @Query("SELECT * FROM academic_evidence WHERE chapterId = :chapterId ORDER BY capturedAtMillis DESC") List<AcademicEvidence> getForChapter(long chapterId);
    @Query("SELECT * FROM academic_evidence WHERE conceptId = :conceptId ORDER BY capturedAtMillis DESC") List<AcademicEvidence> getForConcept(long conceptId);
    @Insert long insert(AcademicEvidence evidence);
    @Update void update(AcademicEvidence evidence);
}
