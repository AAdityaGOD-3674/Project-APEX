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
import com.apex.data.entities.MistakeRecord;
import com.apex.data.entities.Revision;
import com.apex.data.entities.StudySession;
import com.apex.data.entities.StudyTask;
import com.apex.data.entities.Subject;
import com.apex.data.entities.TestRecord;
import com.apex.data.entities.TestChapterCrossRef;
import com.apex.data.entities.Topic;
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
                MasteryHistory.class,
                Topic.class,
                TestChapterCrossRef.class,
                MistakeRecord.class
        },
        version = 3,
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
                            .addMigrations(MIGRATION_2_3)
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
            database.execSQL("ALTER TABLE study_tasks RENAME TO study_tasks_v1");
            database.execSQL("CREATE TABLE study_tasks (_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT, due_at INTEGER, completed INTEGER NOT NULL, created_at INTEGER NOT NULL)");
            database.execSQL("INSERT INTO study_tasks (_id, title, due_at, completed, created_at) SELECT _id, title, due_at, completed, created_at FROM study_tasks_v1");
            database.execSQL("DROP TABLE study_tasks_v1");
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

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE chapters ADD COLUMN syllabusStatus TEXT NOT NULL DEFAULT 'NOT_STARTED'");
            database.execSQL("ALTER TABLE chapters ADD COLUMN understandingStatus TEXT NOT NULL DEFAULT 'UNASSESSED'");
            database.execSQL("ALTER TABLE study_sessions ADD COLUMN subjectId INTEGER");
            database.execSQL("ALTER TABLE study_sessions ADD COLUMN chapterId INTEGER");
            database.execSQL("ALTER TABLE study_sessions ADD COLUMN activityDescription TEXT");
            database.execSQL("ALTER TABLE concepts ADD COLUMN topicId INTEGER");
            database.execSQL("ALTER TABLE concepts ADD COLUMN masteryStatus TEXT NOT NULL DEFAULT 'UNASSESSED'");
            database.execSQL("ALTER TABLE concepts ADD COLUMN understandingStatus TEXT NOT NULL DEFAULT 'UNASSESSED'");
            database.execSQL("ALTER TABLE concepts ADD COLUMN lastRevisionAtMillis INTEGER");
            database.execSQL("ALTER TABLE study_tasks ADD COLUMN subjectId INTEGER");
            database.execSQL("ALTER TABLE study_tasks ADD COLUMN chapterId INTEGER");
            database.execSQL("ALTER TABLE study_tasks ADD COLUMN priority TEXT NOT NULL DEFAULT 'NORMAL'");
            database.execSQL("ALTER TABLE study_tasks ADD COLUMN taskType TEXT NOT NULL DEFAULT 'STUDY'");
            database.execSQL("ALTER TABLE study_tasks ADD COLUMN estimatedDurationMillis INTEGER NOT NULL DEFAULT 0");
            database.execSQL("ALTER TABLE study_tasks ADD COLUMN actualCompletedAtMillis INTEGER");
            database.execSQL("ALTER TABLE study_tasks ADD COLUMN associatedSessionId TEXT");
            database.execSQL("ALTER TABLE tests RENAME TO tests_v2");
            database.execSQL("CREATE TABLE tests (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subjectId INTEGER NOT NULL, conceptId INTEGER, title TEXT, scorePercent REAL, takenAtMillis INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL, examinationType TEXT, maximumMarks REAL NOT NULL DEFAULT 0, marksObtained REAL, accuracyPercent REAL, durationMillis INTEGER, independentlyVerified INTEGER NOT NULL DEFAULT 0)");
            database.execSQL("INSERT INTO tests (id, subjectId, title, scorePercent, takenAtMillis, createdAtMillis) SELECT id, subjectId, title, scorePercent, takenAtMillis, createdAtMillis FROM tests_v2");
            database.execSQL("DROP TABLE tests_v2");
            database.execSQL("ALTER TABLE mastery_history RENAME TO mastery_history_v2");
            database.execSQL("CREATE TABLE mastery_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, conceptId INTEGER NOT NULL, masteryValue REAL, evidenceBasis TEXT, recordedAtMillis INTEGER NOT NULL, masteryStatus TEXT NOT NULL DEFAULT 'UNASSESSED', reliableAssessmentCount INTEGER NOT NULL DEFAULT 0)");
            database.execSQL("INSERT INTO mastery_history (id, conceptId, masteryValue, evidenceBasis, recordedAtMillis) SELECT id, conceptId, masteryValue, evidenceBasis, recordedAtMillis FROM mastery_history_v2");
            database.execSQL("DROP TABLE mastery_history_v2");

            database.execSQL("CREATE TABLE IF NOT EXISTS topics (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, chapterId INTEGER NOT NULL, name TEXT, sortOrder INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL, FOREIGN KEY(chapterId) REFERENCES chapters(id) ON DELETE CASCADE)");
            database.execSQL("CREATE INDEX IF NOT EXISTS index_topics_chapterId ON topics(chapterId)");
            database.execSQL("CREATE TABLE IF NOT EXISTS test_chapter_cross_ref (testId INTEGER NOT NULL, chapterId INTEGER NOT NULL, PRIMARY KEY(testId, chapterId))");
            database.execSQL("CREATE INDEX IF NOT EXISTS index_test_chapter_cross_ref_testId ON test_chapter_cross_ref(testId)");
            database.execSQL("CREATE INDEX IF NOT EXISTS index_test_chapter_cross_ref_chapterId ON test_chapter_cross_ref(chapterId)");
            database.execSQL("CREATE TABLE IF NOT EXISTS mistake_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, testId INTEGER NOT NULL, chapterId INTEGER, category TEXT, notes TEXT, recordedAtMillis INTEGER NOT NULL)");
            database.execSQL("CREATE INDEX IF NOT EXISTS index_mistake_records_testId ON mistake_records(testId)");
            database.execSQL("CREATE INDEX IF NOT EXISTS index_mistake_records_chapterId ON mistake_records(chapterId)");

            database.execSQL("ALTER TABLE academic_evidence RENAME TO academic_evidence_v2");
            database.execSQL("CREATE TABLE academic_evidence (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, conceptId INTEGER, subjectId INTEGER, chapterId INTEGER, sessionId TEXT, testId INTEGER, evidenceType TEXT, sourceType TEXT, source TEXT, confidence TEXT, verificationStatus TEXT, evidenceSummary TEXT, capturedAtMillis INTEGER NOT NULL)");
            database.execSQL("INSERT INTO academic_evidence (id, conceptId, evidenceType, sourceType, confidence, evidenceSummary, capturedAtMillis) SELECT id, CASE WHEN conceptId = 0 THEN NULL ELSE conceptId END, sourceType, sourceType, confidence, evidenceSummary, capturedAtMillis FROM academic_evidence_v2");
            database.execSQL("DROP TABLE academic_evidence_v2");
        }
    };

    public abstract StudyTaskDao studyTaskDao();
    public abstract StudySessionDao studySessionDao();
    public abstract DistractionDao distractionDao();
    public abstract SubjectDao subjectDao();
    public abstract ChapterDao chapterDao();
    public abstract TopicDao topicDao();
    public abstract LectureDao lectureDao();
    public abstract TestRecordDao testRecordDao();
    public abstract RevisionDao revisionDao();
    public abstract ConceptDao conceptDao();
    public abstract AcademicEvidenceDao academicEvidenceDao();
    public abstract VerificationRecordDao verificationRecordDao();
    public abstract MasteryHistoryDao masteryHistoryDao();
    public abstract MistakeRecordDao mistakeRecordDao();
    public abstract TestChapterCrossRefDao testChapterCrossRefDao();
}
