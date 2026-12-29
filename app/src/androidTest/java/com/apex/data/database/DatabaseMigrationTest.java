package com.apex.data.database;

import android.database.sqlite.SQLiteDatabase;
import android.test.AndroidTestCase;

import androidx.room.Room;

import com.apex.data.entities.AcademicEvidence;
import com.apex.data.entities.Chapter;
import com.apex.data.entities.Concept;
import com.apex.data.entities.MasteryHistory;
import com.apex.data.entities.MistakeRecord;
import com.apex.data.entities.Subject;
import com.apex.data.entities.StudyTask;
import com.apex.data.entities.TestChapterCrossRef;
import com.apex.data.entities.TestRecord;
import com.apex.data.entities.Topic;

import java.io.File;

public final class DatabaseMigrationTest extends AndroidTestCase {
    private static final String DATABASE_NAME = "apex-v2-migration-test.db";
    private static final String DATABASE_V1_NAME = "apex-v1-migration-test.db";

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        getContext().deleteDatabase(DATABASE_NAME);
        getContext().deleteDatabase(DATABASE_V1_NAME);
        createVersionTwoDatabase();
    }

    @Override
    protected void tearDown() throws Exception {
        getContext().deleteDatabase(DATABASE_NAME);
        getContext().deleteDatabase(DATABASE_V1_NAME);
        super.tearDown();
    }

    public void testMigrationPreservesTasksAndNewEvidencePersistsAfterReopen() {
        ApexDatabase database = openMigratedDatabase();
        assertEquals(1, database.studyTaskDao().getAll().size());
        StudyTask task = database.studyTaskDao().getAll().get(0);
        assertEquals("Keep this task", task.getTitle());

        Subject subject = new Subject();
        subject.name = "Physics";
        long subjectId = database.subjectDao().insert(subject);
        Chapter chapter = new Chapter();
        chapter.subjectId = subjectId;
        chapter.name = "Mechanics";
        chapter.difficulty = 3;
        chapter.importance = 4;
        long chapterId = database.chapterDao().insert(chapter);
        Topic topic = new Topic();
        topic.chapterId = chapterId;
        topic.name = "Motion";
        long topicId = database.topicDao().insert(topic);
        Concept concept = new Concept();
        concept.chapterId = chapterId;
        concept.topicId = topicId;
        concept.name = "Acceleration";
        long conceptId = database.conceptDao().insert(concept);

        TestRecord test = new TestRecord();
        test.subjectId = subjectId;
        test.conceptId = conceptId;
        test.title = "Chapter check";
        test.maximumMarks = 50;
        test.marksObtained = 42.0;
        test.scorePercent = 84.0;
        test.takenAtMillis = 2000;
        long testId = database.testRecordDao().insert(test);
        database.testChapterCrossRefDao().insert(
                new TestChapterCrossRef(testId, chapterId));

        MistakeRecord mistake = new MistakeRecord();
        mistake.testId = testId;
        mistake.chapterId = chapterId;
        mistake.category = "CALCULATION";
        database.mistakeRecordDao().insert(mistake);

        MasteryHistory history = new MasteryHistory();
        history.conceptId = conceptId;
        history.masteryStatus = "DEVELOPING";
        history.evidenceBasis = "INSUFFICIENT_REPEATED_VERIFIED_EVIDENCE";
        database.masteryHistoryDao().insert(history);

        AcademicEvidence evidence = new AcademicEvidence();
        evidence.evidenceType = "STUDY";
        evidence.sourceType = "SESSION_WITH_RECALL";
        evidence.source = "migration test";
        evidence.confidence = "MODERATE";
        evidence.verificationStatus = "UNVERIFIED";
        evidence.evidenceSummary = "Persisted evidence";
        evidence.capturedAtMillis = 1234L;
        evidence.chapterId = chapterId;
        evidence.conceptId = conceptId;
        database.academicEvidenceDao().insert(evidence);
        database.close();

        ApexDatabase reopened = openMigratedDatabase();
        assertEquals(1, reopened.studyTaskDao().getAll().size());
        assertEquals(1, reopened.academicEvidenceDao().getAll().size());
        assertEquals(1, reopened.subjectDao().getAll().size());
        assertEquals(1, reopened.topicDao().getForChapter(chapterId).size());
        assertEquals(1, reopened.conceptDao().getForChapter(chapterId).size());
        assertEquals(1, reopened.testChapterCrossRefDao()
                .getTestsForChapter(chapterId).size());
        assertEquals("Acceleration",
                reopened.conceptDao().getById(conceptId).name);
        assertEquals(conceptId,
                reopened.testRecordDao().getAll().get(0).conceptId.longValue());
        assertEquals("CALCULATION",
                reopened.mistakeRecordDao().getAll().get(0).category);
        assertEquals("DEVELOPING",
                reopened.masteryHistoryDao().getForConcept(conceptId).get(0).masteryStatus);
        assertEquals("Persisted evidence",
                reopened.academicEvidenceDao().getAll().get(0).evidenceSummary);
        reopened.close();
    }

    public void testLegacySqliteTaskDataSurvivesRoomMigration() {
        File path = getContext().getDatabasePath(DATABASE_V1_NAME);
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(path, null);
        db.execSQL("CREATE TABLE study_tasks (_id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, due_at INTEGER, completed INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL)");
        db.execSQL("INSERT INTO study_tasks (title, due_at, completed, created_at) VALUES ('Legacy task', NULL, 0, 500)");
        db.setVersion(1);
        db.close();

        ApexDatabase migrated = Room.databaseBuilder(
                        getContext(), ApexDatabase.class, DATABASE_V1_NAME)
                .addMigrations(ApexDatabase.MIGRATION_1_2,
                        ApexDatabase.MIGRATION_2_3)
                .allowMainThreadQueries()
                .build();
        assertEquals(1, migrated.studyTaskDao().getAll().size());
        assertEquals("Legacy task", migrated.studyTaskDao().getAll().get(0).getTitle());
        migrated.close();
    }

    private ApexDatabase openMigratedDatabase() {
        return Room.databaseBuilder(getContext(), ApexDatabase.class, DATABASE_NAME)
                .addMigrations(ApexDatabase.MIGRATION_2_3)
                .allowMainThreadQueries()
                .build();
    }

    private void createVersionTwoDatabase() {
        File path = getContext().getDatabasePath(DATABASE_NAME);
        File parent = path.getParentFile();
        if (parent != null && !parent.exists()) {
            assertTrue(parent.mkdirs());
        }
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(path, null);
        db.execSQL("CREATE TABLE subjects (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT, examWeight INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE chapters (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subjectId INTEGER NOT NULL, name TEXT, difficulty INTEGER NOT NULL, importance INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL, FOREIGN KEY(subjectId) REFERENCES subjects(id) ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX index_chapters_subjectId ON chapters(subjectId)");
        db.execSQL("CREATE TABLE study_tasks (_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT, due_at INTEGER, completed INTEGER NOT NULL, created_at INTEGER NOT NULL)");
        db.execSQL("INSERT INTO study_tasks (title, due_at, completed, created_at) VALUES ('Keep this task', NULL, 0, 100)");
        db.execSQL("CREATE TABLE study_sessions (id TEXT PRIMARY KEY NOT NULL, startedAtMillis INTEGER NOT NULL, activeElapsedMillis INTEGER NOT NULL, pausedElapsedMillis INTEGER NOT NULL, plannedDurationMillis INTEGER NOT NULL, profile TEXT, state TEXT, endedAtMillis INTEGER NOT NULL, interruptionCount INTEGER NOT NULL, completed INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE distractions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId TEXT, timestampMillis INTEGER NOT NULL, packageName TEXT, disposition TEXT)");
        db.execSQL("CREATE TABLE lectures (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, chapterId INTEGER NOT NULL, title TEXT, sourceUri TEXT, durationMillis INTEGER NOT NULL, transcriptStatus TEXT, createdAtMillis INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE tests (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subjectId INTEGER NOT NULL, title TEXT, scorePercent REAL NOT NULL, takenAtMillis INTEGER NOT NULL, createdAtMillis INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE revisions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, chapterId INTEGER NOT NULL, scheduledAtMillis INTEGER NOT NULL, completedAtMillis INTEGER NOT NULL, status TEXT)");
        db.execSQL("CREATE TABLE concepts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, chapterId INTEGER NOT NULL, name TEXT, updatedAtMillis INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE academic_evidence (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, conceptId INTEGER NOT NULL, sourceType TEXT, confidence TEXT, evidenceSummary TEXT, capturedAtMillis INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE verification_records (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, evidenceId INTEGER NOT NULL, verificationMethod TEXT, result TEXT, confidence TEXT, verifiedAtMillis INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE mastery_history (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, conceptId INTEGER NOT NULL, masteryValue REAL NOT NULL, evidenceBasis TEXT, recordedAtMillis INTEGER NOT NULL)");
        db.setVersion(2);
        db.close();
    }
}
