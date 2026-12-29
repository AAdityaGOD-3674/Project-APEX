package com.apex.data.repositories;

import android.content.Context;

import com.apex.data.database.ApexDatabase;
import com.apex.data.entities.StudyTask;
import com.apex.data.entities.Revision;
import com.apex.data.entities.AcademicEvidence;

import java.util.List;

public final class TaskRepository implements AutoCloseable {
    private final ApexDatabase database;

    public TaskRepository(Context context) {
        database = ApexDatabase.getInstance(context);
    }

    public List<StudyTask> getAllTasks() {
        return database.studyTaskDao().getAll();
    }

    public StudyTask getTask(long id) {
        return database.studyTaskDao().getById(id);
    }

    public long addTask(String title, Long dueAtMillis) {
        StudyTask task = new StudyTask();
        task.setTitle(title);
        task.setDueAtMillis(dueAtMillis);
        task.setCompleted(false);
        return addTask(task);
    }

    public long addTask(StudyTask task) {
        if (task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Task title is required");
        }
        return database.studyTaskDao().insert(task);
    }

    public void setCompleted(long taskId, boolean completed) {
        database.runInTransaction(() -> {
            StudyTask task = database.studyTaskDao().getById(taskId);
            if (task == null) {
                throw new IllegalStateException("The selected study task no longer exists");
            }
            task.setCompleted(completed);
            task.setActualCompletedAtMillis(
                    completed ? System.currentTimeMillis() : null);
            database.studyTaskDao().update(task);
            if (completed && "REVISION".equals(task.getTaskType())
                    && task.getChapterId() != null) {
                Revision revision = new Revision();
                revision.chapterId = task.getChapterId();
                revision.scheduledAtMillis = task.getDueAtMillis() == null
                        ? System.currentTimeMillis() : task.getDueAtMillis();
                revision.completedAtMillis = System.currentTimeMillis();
                revision.status = "COMPLETED";
                database.revisionDao().insert(revision);
                AcademicEvidence evidence = new AcademicEvidence();
                evidence.subjectId = task.getSubjectId();
                evidence.chapterId = task.getChapterId();
                evidence.sessionId = task.getAssociatedSessionId();
                evidence.evidenceType = "REVISION";
                evidence.sourceType = "COMPLETED_REVISION_TASK";
                evidence.source = "APEX task";
                evidence.confidence = "LOW";
                evidence.verificationStatus = "ACTIVITY_ONLY";
                evidence.evidenceSummary =
                        "Revision task completed; recall not independently checked.";
                evidence.capturedAtMillis = revision.completedAtMillis;
                database.academicEvidenceDao().insert(evidence);
                for (com.apex.data.entities.Concept concept
                        : database.conceptDao().getForChapter(task.getChapterId())) {
                    concept.lastRevisionAtMillis = revision.completedAtMillis;
                    concept.updatedAtMillis = revision.completedAtMillis;
                    database.conceptDao().update(concept);
                }
            }
        });
    }

    public void deleteTask(long taskId) {
        int deleted = database.studyTaskDao().deleteById(taskId);
        if (deleted != 1) {
            throw new IllegalStateException("The selected study task no longer exists");
        }
    }

    public void associateSession(long taskId, String sessionId) {
        StudyTask task = database.studyTaskDao().getById(taskId);
        if (task == null) {
            throw new IllegalStateException("The selected study task no longer exists");
        }
        task.setAssociatedSessionId(sessionId);
        database.studyTaskDao().update(task);
    }

    @Override
    public void close() {
        // The Room singleton is shared by the application and other repositories.
    }
}
