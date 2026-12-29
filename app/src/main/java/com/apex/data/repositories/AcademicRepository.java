package com.apex.data.repositories;

import android.content.Context;

import com.apex.data.database.ApexDatabase;
import com.apex.data.database.MistakeRecordDao;
import com.apex.data.entities.AcademicEvidence;
import com.apex.data.entities.Chapter;
import com.apex.data.entities.Concept;
import com.apex.data.entities.MasteryHistory;
import com.apex.data.entities.MistakeRecord;
import com.apex.data.entities.Subject;
import com.apex.data.entities.TestChapterCrossRef;
import com.apex.data.entities.TestRecord;
import com.apex.data.entities.Topic;
import com.apex.data.entities.Revision;
import com.apex.data.entities.VerificationRecord;
import com.apex.veritas.MasteryEngine;

import java.util.ArrayList;
import java.util.List;

public final class AcademicRepository {
    private final ApexDatabase database;
    private final MasteryEngine masteryEngine = new MasteryEngine();

    public AcademicRepository(Context context) {
        database = ApexDatabase.getInstance(context);
    }

    public List<Subject> getSubjects() { return database.subjectDao().getAll(); }
    public List<Chapter> getChapters() { return database.chapterDao().getAll(); }
    public List<Chapter> getChapters(long subjectId) { return database.chapterDao().getForSubject(subjectId); }
    public List<Topic> getTopics(long chapterId) { return database.topicDao().getForChapter(chapterId); }
    public List<Concept> getConcepts(long chapterId) { return database.conceptDao().getForChapter(chapterId); }
    public List<Concept> getConcepts() { return database.conceptDao().getAll(); }
    public List<MasteryHistory> getMasteryHistory(long conceptId) {
        return database.masteryHistoryDao().getForConcept(conceptId);
    }
    public List<TestRecord> getTests() { return database.testRecordDao().getAll(); }
    public List<AcademicEvidence> getEvidence() { return database.academicEvidenceDao().getAll(); }
    public List<MistakeRecord> getMistakes() { return database.mistakeRecordDao().getAll(); }
    public List<MistakeRecordDao.MistakeCount> getMistakeCounts() {
        return database.mistakeRecordDao().getCountsByCategory();
    }
    public int getConceptCount(String status) {
        return database.conceptDao().countByMasteryStatus(status);
    }
    public int getCompletedRevisionCount() {
        return database.revisionDao().countCompleted();
    }
    public int getCompletedRevisionCount(long chapterId) {
        return database.revisionDao().countCompletedForChapter(chapterId);
    }

    public void updateChapter(Chapter chapter) { database.chapterDao().update(chapter); }
    public void updateTopic(Topic topic) { database.topicDao().update(topic); }
    public void updateConcept(Concept concept) { database.conceptDao().update(concept); }

    public long addSubject(String name) {
        String cleanName = requireName(name, "Subject");
        Subject existing = database.subjectDao().getByName(cleanName);
        if (existing != null) {
            return existing.id;
        }
        Subject subject = new Subject();
        subject.name = cleanName;
        return database.subjectDao().insert(subject);
    }

    public long addChapter(long subjectId, String name, int difficulty, int importance) {
        if (database.subjectDao().getById(subjectId) == null) {
            throw new IllegalArgumentException("Select an existing subject");
        }
        Chapter chapter = new Chapter();
        chapter.subjectId = subjectId;
        chapter.name = requireName(name, "Chapter");
        chapter.difficulty = Math.max(1, Math.min(5, difficulty));
        chapter.importance = Math.max(1, Math.min(5, importance));
        return database.chapterDao().insert(chapter);
    }

    public long addTopic(long chapterId, String name) {
        if (database.chapterDao().getById(chapterId) == null) {
            throw new IllegalArgumentException("Select an existing chapter");
        }
        Topic topic = new Topic();
        topic.chapterId = chapterId;
        topic.name = requireName(name, "Topic");
        List<Topic> existing = database.topicDao().getForChapter(chapterId);
        topic.sortOrder = existing.size();
        return database.topicDao().insert(topic);
    }

    public long addConcept(long chapterId, Long topicId, String name) {
        if (database.chapterDao().getById(chapterId) == null) {
            throw new IllegalArgumentException("Select an existing chapter");
        }
        if (topicId != null) {
            Topic topic = database.topicDao().getById(topicId);
            if (topic == null || topic.chapterId != chapterId) {
                throw new IllegalArgumentException(
                        "The selected topic must belong to the selected chapter");
            }
        }
        Concept concept = new Concept();
        concept.chapterId = chapterId;
        concept.topicId = topicId;
        concept.name = requireName(name, "Concept");
        long[] insertedId = {0};
        database.runInTransaction(() -> {
            insertedId[0] = database.conceptDao().insert(concept);
            updateMasteryForChapters(java.util.Collections.singletonList(chapterId));
        });
        return insertedId[0];
    }

    public void setChapterSyllabusStatus(Chapter chapter, String status) {
        if (!java.util.Arrays.asList("NOT_STARTED", "IN_PROGRESS", "COMPLETED")
                .contains(status)) {
            throw new IllegalArgumentException("Unknown syllabus status");
        }
        chapter.syllabusStatus = status;
        database.chapterDao().update(chapter);
    }

    public void recordCompletedRevision(long chapterId) {
        Revision revision = new Revision();
        revision.chapterId = chapterId;
        revision.scheduledAtMillis = System.currentTimeMillis();
        revision.completedAtMillis = revision.scheduledAtMillis;
        revision.status = "COMPLETED";
        database.revisionDao().insert(revision);
    }

    public List<TestRecord> getTestsForChapter(long chapterId) {
        List<TestRecord> result = new ArrayList<>();
        for (Long testId : database.testChapterCrossRefDao().getTestsForChapter(chapterId)) {
            TestRecord test = database.testRecordDao().getById(testId);
            if (test != null) result.add(test);
        }
        return result;
    }

    public long recordTest(String name, String examinationType, long subjectId,
                           List<Long> chapterIds, double maximumMarks,
                           Double marksObtained, Double accuracyPercent,
                           Long durationMillis, Long conceptId,
                           boolean independentlyVerified,
                           long takenAtMillis, String mistakeCategories) {
        if (database.subjectDao().getById(subjectId) == null) {
            throw new IllegalArgumentException("Select an existing subject");
        }
        if (conceptId != null) {
            Concept concept = database.conceptDao().getById(conceptId);
            if (concept == null || !chapterIds.contains(concept.chapterId)) {
                throw new IllegalArgumentException(
                        "The selected concept must belong to a covered chapter");
            }
        }
        if (!Double.isFinite(maximumMarks) || maximumMarks <= 0
                || marksObtained != null
                && (!Double.isFinite(marksObtained)
                || marksObtained < 0 || marksObtained > maximumMarks)
                || accuracyPercent != null
                && (!Double.isFinite(accuracyPercent)
                || accuracyPercent < 0 || accuracyPercent > 100)) {
            throw new IllegalArgumentException("Enter valid test marks");
        }

        TestRecord test = new TestRecord();
        test.title = requireName(name, "Test name");
        test.examinationType = examinationType;
        test.subjectId = subjectId;
        test.conceptId = conceptId;
        test.maximumMarks = maximumMarks;
        test.marksObtained = marksObtained;
        test.accuracyPercent = accuracyPercent;
        test.durationMillis = durationMillis;
        test.independentlyVerified = independentlyVerified;
        test.takenAtMillis = takenAtMillis;
        test.scorePercent = marksObtained == null ? null
                : marksObtained / maximumMarks * 100.0;

        long[] insertedId = {0};
        database.runInTransaction(() -> {
            long testId = database.testRecordDao().insert(test);
            insertedId[0] = testId;
            for (Long chapterId : chapterIds) {
                Chapter chapter = database.chapterDao().getById(chapterId);
                if (chapter == null || chapter.subjectId != subjectId) {
                    throw new IllegalArgumentException(
                            "Test chapters must belong to the selected subject");
                }
                database.testChapterCrossRefDao().insert(
                        new TestChapterCrossRef(testId, chapterId));
            }
            String[] categories = mistakeCategories == null
                    ? new String[0] : mistakeCategories.split(",");
            for (String value : categories) {
                String category = value.trim();
                if (!category.isEmpty()) {
                    MistakeRecord mistake = new MistakeRecord();
                    mistake.testId = testId;
                    mistake.chapterId = chapterIds.isEmpty() ? null : chapterIds.get(0);
                    mistake.category = category;
                    database.mistakeRecordDao().insert(mistake);
                }
            }
            AcademicEvidence evidence = new AcademicEvidence();
            evidence.evidenceType = "ASSESSMENT";
            evidence.sourceType = "TEST_RESULT";
            evidence.source = test.title;
            evidence.confidence = independentlyVerified ? "HIGH" : "MODERATE";
            evidence.verificationStatus = independentlyVerified
                    ? "INDEPENDENTLY_VERIFIED" : "SELF_REPORTED";
            evidence.evidenceSummary = marksObtained == null
                    ? "Test recorded; score not provided."
                    : "Test result: " + marksObtained + " of " + maximumMarks + ".";
            evidence.capturedAtMillis = takenAtMillis;
            evidence.subjectId = subjectId;
            evidence.chapterId = chapterIds.isEmpty() ? null : chapterIds.get(0);
            evidence.conceptId = conceptId;
            evidence.testId = testId;
            long evidenceId = database.academicEvidenceDao().insert(evidence);
            if (independentlyVerified) {
                VerificationRecord verification = new VerificationRecord();
                verification.evidenceId = evidenceId;
                verification.verificationMethod = "INDEPENDENT_EVALUATION_RECORDED";
                verification.result = "CONFIRMED_BY_USER";
                verification.confidence = "HIGH";
                verification.verifiedAtMillis = takenAtMillis;
                database.verificationRecordDao().insert(verification);
            }
            updateMasteryForChapters(chapterIds);
        });
        return insertedId[0];
    }

    public void addStudyEvidence(long subjectId, long chapterId, String summary,
                                 boolean recallCheckPassed) {
        addStudyEvidence(subjectId, chapterId, null, summary, recallCheckPassed);
    }

    public void addStudyEvidence(long subjectId, long chapterId, String sessionId,
                                 String summary, boolean recallCheckPassed) {
        addStudyEvidence(subjectId, chapterId, null, sessionId, summary,
                recallCheckPassed);
    }

    public void addStudyEvidence(long subjectId, long chapterId, Long conceptId,
                                 String sessionId, String summary,
                                 boolean recallCheckPassed) {
        Chapter chapter = database.chapterDao().getById(chapterId);
        if (chapter == null || chapter.subjectId != subjectId) {
            throw new IllegalArgumentException(
                    "Study evidence must match an existing subject and chapter");
        }
        if (sessionId != null) {
            com.apex.data.entities.StudySession session =
                    database.studySessionDao().getById(sessionId);
            if (session == null || !session.completed
                    || session.chapterId == null || session.chapterId != chapterId) {
                throw new IllegalArgumentException(
                        "Select a completed session linked to this chapter");
            }
        }
        if (conceptId != null) {
            Concept concept = database.conceptDao().getById(conceptId);
            if (concept == null || concept.chapterId != chapterId) {
                throw new IllegalArgumentException(
                        "The selected concept must belong to this chapter");
            }
        }
        database.runInTransaction(() -> {
            AcademicEvidence evidence = new AcademicEvidence();
            evidence.subjectId = subjectId;
            evidence.chapterId = chapterId;
            evidence.conceptId = conceptId;
            evidence.sessionId = sessionId;
            evidence.evidenceType = "STUDY";
            evidence.sourceType = recallCheckPassed
                    ? "SESSION_WITH_RECALL" : "STUDY_SESSION";
            evidence.source = "APEX focus session";
            evidence.confidence = recallCheckPassed ? "MODERATE" : "LOW";
            evidence.verificationStatus = "UNVERIFIED";
            evidence.evidenceSummary = summary;
            evidence.capturedAtMillis = System.currentTimeMillis();
            database.academicEvidenceDao().insert(evidence);
            updateMasteryForChapters(
                    java.util.Collections.singletonList(chapterId));
        });
    }

    public void recordFocusSessionEvidence(com.apex.data.entities.StudySession session) {
        if (session.subjectId == null || session.chapterId == null
                || session.activeElapsedMillis <= 0) {
            return;
        }
        database.runInTransaction(() -> {
            AcademicEvidence evidence = new AcademicEvidence();
            evidence.subjectId = session.subjectId;
            evidence.chapterId = session.chapterId;
            evidence.sessionId = session.id;
            evidence.evidenceType = "STUDY";
            evidence.sourceType = "RECORDED_FOCUS_SESSION";
            evidence.source = "APEX focus session";
            evidence.confidence = "LOW";
            evidence.verificationStatus = "ACTIVITY_ONLY";
            evidence.evidenceSummary = session.activityDescription == null
                    ? "Recorded focus session; understanding not verified."
                    : "Focus session: " + session.activityDescription;
            evidence.capturedAtMillis = session.endedAtMillis;
            database.academicEvidenceDao().insert(evidence);
            updateMasteryForChapters(
                    java.util.Collections.singletonList(session.chapterId));
        });
    }

    public void reclassifyEvidence(AcademicEvidence evidence, String confidence,
                                   String verificationStatus) {
        if (!java.util.Arrays.asList("LOW", "MODERATE", "HIGH").contains(confidence)) {
            throw new IllegalArgumentException("Unknown evidence confidence");
        }
        if ("HIGH".equals(confidence)
                && !"INDEPENDENTLY_VERIFIED".equals(verificationStatus)) {
            throw new IllegalArgumentException(
                    "High confidence requires independently verified work");
        }
        database.runInTransaction(() -> {
            evidence.confidence = confidence;
            evidence.verificationStatus = verificationStatus;
            database.academicEvidenceDao().update(evidence);
            if (evidence.testId != null) {
                TestRecord test = database.testRecordDao().getById(evidence.testId);
                if (test != null) {
                    test.independentlyVerified =
                            "INDEPENDENTLY_VERIFIED".equals(verificationStatus)
                                    && "HIGH".equals(confidence);
                    database.testRecordDao().update(test);
                }
            }
            if ("INDEPENDENTLY_VERIFIED".equals(verificationStatus)) {
                VerificationRecord verification = new VerificationRecord();
                verification.evidenceId = evidence.id;
                verification.verificationMethod = "INDEPENDENT_EVALUATION_RECORDED";
                verification.result = "CONFIRMED_BY_USER";
                verification.confidence = confidence;
                verification.verifiedAtMillis = System.currentTimeMillis();
                database.verificationRecordDao().insert(verification);
            }
            if (evidence.chapterId != null) {
                updateMasteryForChapters(
                        java.util.Collections.singletonList(evidence.chapterId));
            }
        });
    }

    private void updateMasteryForChapters(List<Long> chapterIds) {
        for (Long chapterId : chapterIds) {
            Chapter chapter = database.chapterDao().getById(chapterId);
            if (chapter == null) continue;
            List<TestRecord> tests = getTestsForChapter(chapterId);
            boolean hasStudyEvidence = !database.academicEvidenceDao()
                    .getForChapter(chapterId).isEmpty();
            MasteryEngine.Result result = masteryEngine.evaluate(hasStudyEvidence, tests);
            chapter.understandingStatus = result.status;
            database.chapterDao().update(chapter);
            for (Concept concept : database.conceptDao().getForChapter(chapterId)) {
                List<TestRecord> conceptTests =
                        database.testRecordDao().getForConcept(concept.id);
                boolean hasConceptEvidence = !database.academicEvidenceDao()
                        .getForConcept(concept.id).isEmpty();
                MasteryEngine.Result conceptResult =
                        masteryEngine.evaluate(hasConceptEvidence, conceptTests);
                concept.masteryStatus = conceptResult.status;
                concept.understandingStatus = conceptResult.status;
                concept.updatedAtMillis = System.currentTimeMillis();
                database.conceptDao().update(concept);

                MasteryHistory history = new MasteryHistory();
                history.conceptId = concept.id;
                history.masteryStatus = conceptResult.status;
                history.reliableAssessmentCount = conceptResult.reliableAssessmentCount;
                history.masteryValue = conceptResult.averagePercent;
                history.evidenceBasis = conceptResult.evidenceBasis;
                database.masteryHistoryDao().insert(history);
            }
        }
    }

    private String requireName(String name, String type) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException(type + " name is required");
        }
        return name.trim();
    }
}
