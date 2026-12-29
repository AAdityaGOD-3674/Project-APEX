package com.apex.data.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.apex.data.entities.AcademicEvidence;
import com.apex.data.entities.Chapter;
import com.apex.data.entities.Concept;
import com.apex.data.entities.Distraction;
import com.apex.data.entities.Lecture;
import com.apex.data.entities.MasteryHistory;
import com.apex.data.entities.Revision;
import com.apex.data.entities.StudySession;
import com.apex.data.entities.StudyTask;
import com.apex.data.entities.Subject;
import com.apex.data.entities.TestRecord;
import com.apex.data.entities.VerificationRecord;

@Database(
        entities = {
                Subject.class,
                Chapter.class,
                StudyTask.class,
                StudySession.class,
                Distraction.class,
                Lecture.class,
                TestRecord.class,
                Revision.class,
                Concept.class,
                AcademicEvidence.class,
                VerificationRecord.class,
                MasteryHistory.class
        },
        version = 2,
        exportSchema = false)
public abstract class ApexDatabase extends RoomDatabase {
    private static volatile ApexDatabase instance;

    public static ApexDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (ApexDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    ApexDatabase.class,
                                    "apex.db")
                            .addMigrations(MIGRATION_1_2)
                            .fallbackToDestructiveMigration()
                            .allowMainThreadQueries()
                            .build();
                }
            }
        }
        return instance;
    }

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS subjects (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT, examWeight INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS chapters (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subjectId INTEGER NOT NULL, name TEXT, difficulty INTEGER NOT NULL, importance INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL, FOREIGN KEY(subjectId) REFERENCES subjects(id) ON DELETE CASCADE)");
            database.execSQL("CREATE INDEX IF NOT EXISTS index_chapters_subjectId ON chapters(subjectId)");
            database.execSQL("CREATE TABLE IF NOT EXISTS study_sessions (id TEXT PRIMARY KEY NOT NULL, startedAtMillis INTEGER NOT NULL, activeElapsedMillis INTEGER NOT NULL, pausedElapsedMillis INTEGER NOT NULL, plannedDurationMillis INTEGER NOT NULL, profile TEXT, state TEXT, endedAtMillis INTEGER NOT NULL, interruptionCount INTEGER NOT NULL, completed INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS distractions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId TEXT, timestampMillis INTEGER NOT NULL, packageName TEXT, disposition TEXT)");
            database.execSQL("CREATE TABLE IF NOT EXISTS lectures (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, chapterId INTEGER NOT NULL, title TEXT, sourceUri TEXT, durationMillis INTEGER NOT NULL, transcriptStatus TEXT, createdAtMillis INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS tests (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subjectId INTEGER NOT NULL, title TEXT, scorePercent REAL NOT NULL, takenAtMillis INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS revisions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, chapterId INTEGER NOT NULL, scheduledAtMillis INTEGER NOT NULL, completedAtMillis INTEGER NOT NULL, status TEXT)");
            database.execSQL("CREATE TABLE IF NOT EXISTS concepts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, chapterId INTEGER NOT NULL, name TEXT, updatedAtMillis INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS academic_evidence (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, conceptId INTEGER NOT NULL, sourceType TEXT, confidence TEXT, evidenceSummary TEXT, capturedAtMillis INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS verification_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, evidenceId INTEGER NOT NULL, verificationMethod TEXT, result TEXT, confidence TEXT, verifiedAtMillis INTEGER NOT NULL)");
            database.execSQL("CREATE TABLE IF NOT EXISTS mastery_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, conceptId INTEGER NOT NULL, masteryValue REAL NOT NULL, evidenceBasis TEXT, recordedAtMillis INTEGER NOT NULL)");
        }
    };

    public abstract StudyTaskDao studyTaskDao();
    public abstract StudySessionDao studySessionDao();
    public abstract DistractionDao distractionDao();
    public abstract SubjectDao subjectDao();
    public abstract ChapterDao chapterDao();
    public abstract LectureDao lectureDao();
    public abstract TestRecordDao testRecordDao();
    public abstract RevisionDao revisionDao();
    public abstract ConceptDao conceptDao();
    public abstract AcademicEvidenceDao academicEvidenceDao();
    public abstract VerificationRecordDao verificationRecordDao();
    public abstract MasteryHistoryDao masteryHistoryDao();
}
