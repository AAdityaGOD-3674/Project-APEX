package com.apex.data.repositories;

import android.content.Context;

import com.apex.data.database.ApexDatabase;
import com.apex.data.entities.Distraction;
import com.apex.data.entities.StudySession;

import java.util.Calendar;
import java.util.List;
import java.util.UUID;

public final class FocusRepository {
    private final ApexDatabase database;

    public FocusRepository(Context context) {
        database = ApexDatabase.getInstance(context);
    }

    public StudySession startSession(int durationMillis, String profile) {
        StudySession session = new StudySession();
        session.id = UUID.randomUUID().toString();
        session.startedAtMillis = System.currentTimeMillis();
        session.activeElapsedMillis = 0;
        session.pausedElapsedMillis = 0;
        session.endedAtMillis = 0;
        session.plannedDurationMillis = durationMillis;
        session.profile = profile;
        session.state = "RUNNING";
        session.interruptionCount = 0;
        session.completed = false;
        database.studySessionDao().insert(session);
        return session;
    }

    public void updateSession(StudySession session) {
        database.studySessionDao().update(session);
    }

    public StudySession getById(String id) {
        return database.studySessionDao().getById(id);
    }

    public StudySession getActiveSession() {
        return database.studySessionDao().getActiveSession();
    }

    public List<StudySession> getRecentSessions() {
        return database.studySessionDao().getRecent();
    }

    public List<StudySession> getCompletedToday() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        long dayStart = calendar.getTimeInMillis();
        calendar.add(Calendar.DAY_OF_YEAR, 1);
        return database.studySessionDao()
                .getCompletedInRange(dayStart, calendar.getTimeInMillis());
    }

    public void recordDistraction(String sessionId, String packageName, String disposition) {
        Distraction distraction = new Distraction();
        distraction.sessionId = sessionId;
        distraction.timestampMillis = System.currentTimeMillis();
        distraction.packageName = packageName;
        distraction.disposition = disposition;
        database.distractionDao().insert(distraction);
    }
}
