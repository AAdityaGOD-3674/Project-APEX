package com.apex.data.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import com.apex.data.entities.Revision;
import java.util.List;
@Dao public interface RevisionDao {
    @Query("SELECT * FROM revisions ORDER BY scheduledAtMillis") List<Revision> getAll();
    @Insert long insert(Revision revision);
}
