package com.apex.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.TextView;
import android.provider.Settings;

import com.apex.R;
import com.apex.data.entities.StudyTask;
import com.apex.data.entities.StudySession;
import com.apex.data.entities.Subject;
import com.apex.data.entities.Chapter;
import com.apex.data.entities.Topic;
import com.apex.data.entities.Concept;
import com.apex.data.entities.TestRecord;
import com.apex.data.entities.AcademicEvidence;
import com.apex.data.database.MistakeRecordDao;
import com.apex.data.repositories.AcademicRepository;
import com.apex.data.repositories.FocusRepository;
import com.apex.data.repositories.TaskRepository;
import com.apex.focusengine.FocusTimerCalculator;
import com.apex.veritas.MasteryEngine;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final String STATE_SECTION = "selected_section";
    private static final String PREFS_NAME = "apex_preferences";
    private static final String PREF_DAILY_TARGET = "daily_target_minutes";
    private static final int DEFAULT_TARGET_MINUTES = 120;
    private static final String PREF_FOCUS_SESSION_ID = "focus_session_id";
    private static final String PREF_FOCUS_RUNNING_SINCE = "focus_running_since";
    private static final String PREF_FOCUS_ACCUMULATED = "focus_accumulated";
    private static final String PREF_FOCUS_PAUSED_AT = "focus_paused_at";
    private static final String PREF_FOCUS_PLANNED = "focus_planned";
    private static final String PREF_FOCUS_PROFILE = "focus_profile";
    private static final String PREF_FOCUS_STATE = "focus_state";
    private static final String PREF_FOCUS_DURATION = "focus_duration_minutes";
    private static final String PREF_FOCUS_TASK_ID = "focus_task_id";
    private static final int DEFAULT_FOCUS_MINUTES = 25;

    private static final String[] SECTIONS = {
            "HOME", "PLAN", "FOCUS", "AI", "STATS"
    };

    private LinearLayout pageContent;
    private LinearLayout bottomNavigation;
    private TaskRepository taskRepository;
    private FocusRepository focusRepository;
    private AcademicRepository academicRepository;
    private int selectedSection;
    private TextView focusTimerView;
    private TextView focusStatusView;
    private final Handler focusHandler = new Handler();
    private final Runnable focusTicker = new Runnable() {
        @Override
        public void run() {
            if (selectedSection == 2) {
                refreshFocusTimer();
                monitorForegroundApp();
                focusHandler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        pageContent = findViewById(R.id.page_content);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        taskRepository = new TaskRepository(this);
        focusRepository = new FocusRepository(this);
        academicRepository = new AcademicRepository(this);
        ensureDefaultSubjects();

        if (savedInstanceState != null) {
            selectedSection = savedInstanceState.getInt(STATE_SECTION, 0);
        }
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_SECTION, selectedSection);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (selectedSection == 2) {
            focusHandler.removeCallbacks(focusTicker);
            focusHandler.post(focusTicker);
        }
    }

    @Override
    protected void onPause() {
        focusHandler.removeCallbacks(focusTicker);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        focusHandler.removeCallbacks(focusTicker);
        taskRepository.close();
        super.onDestroy();
    }

    private void render() {
        pageContent.removeAllViews();
        renderNavigation();

        switch (selectedSection) {
            case 1:
                renderPlan();
                break;
            case 2:
                renderFocus();
                break;
            case 3:
                renderVeritas();
                break;
            case 4:
                renderStats();
                break;
            default:
                renderHome();
                break;
        }
    }

    private void renderNavigation() {
        bottomNavigation.removeAllViews();
        for (int i = 0; i < SECTIONS.length; i++) {
            final int sectionIndex = i;
            Button button = new Button(this);
            button.setAllCaps(false);
            button.setText(SECTIONS[i]);
            button.setTextSize(11);
            button.setTextColor(getColor(i == selectedSection
                    ? R.color.apex_ice : R.color.apex_muted));
            button.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            button.setMinHeight(dp(48));
            button.setMinimumHeight(dp(48));
            button.setPadding(dp(3), 0, dp(3), 0);
            button.setContentDescription("Open " + SECTIONS[i].toLowerCase(Locale.ROOT));
            button.setOnClickListener(view -> {
                selectedSection = sectionIndex;
                render();
                ScrollView scrollView = findViewById(R.id.content_scroll);
                scrollView.smoothScrollTo(0, 0);
            });
            bottomNavigation.addView(button, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
    }

    private void renderHome() {
        addEyebrow("TODAY");
        addHeading(DateFormat.getDateInstance(DateFormat.FULL).format(new Date()));
        addBody("A clear view of your academic priorities. Your records are stored locally.");

        LinearLayout targetPanel = createPanel();
        addPanelHeading(targetPanel, "DAILY STUDY TARGET");
        TextView targetValue = addPanelText(targetPanel, "", 26, true, R.color.apex_text);
        int targetMinutes = getDailyTarget();
        targetValue.setText(formatDuration(targetMinutes));
        long todayFocusMillis = 0;
        for (StudySession session : focusRepository.getCompletedToday()) {
            todayFocusMillis += session.activeElapsedMillis;
        }
        addPanelText(targetPanel, formatDurationMillis(todayFocusMillis) + " focused today",
                13, false, R.color.apex_muted);
        addActionButton(targetPanel, "EDIT DAILY TARGET", this::showTargetDialog);
        addPanelToPage(targetPanel);

        List<StudyTask> tasks = taskRepository.getAllTasks();
        int completed = 0;
        for (StudyTask task : tasks) {
            if (task.isCompleted()) {
                completed++;
            }
        }

        Calendar today = Calendar.getInstance();
        int year = today.get(Calendar.YEAR);
        int dayOfYear = today.get(Calendar.DAY_OF_YEAR);

        LinearLayout todayPanel = createPanel();
        addPanelHeading(todayPanel, "TODAY'S AGENDA");
        int dueToday = 0;
        for (StudyTask task : tasks) {
            if (!task.isCompleted() && isSameDay(task.getDueAtMillis(), year, dayOfYear)) {
                addPanelText(todayPanel, task.getTitle(), 14, false, R.color.apex_text);
                dueToday++;
            }
        }
        if (dueToday == 0) {
            addPanelText(todayPanel,
                    "No tasks due today. Study-session scheduling is not available yet.",
                    13, false, R.color.apex_muted);
        }
        addPanelToPage(todayPanel);

        LinearLayout queuePanel = createPanel();
        addPanelHeading(queuePanel, "ACADEMIC PRIORITIES");
        addPanelText(queuePanel,
                completed + " complete  /  " + (tasks.size() - completed) + " pending",
                15, true, R.color.apex_text);
        if (tasks.isEmpty()) {
            addPanelText(queuePanel, "No tasks yet. Add an assignment or study priority to get started.",
                    13, false, R.color.apex_muted);
        } else {
            int shown = 0;
            for (StudyTask task : tasks) {
                if (task.isCompleted()) {
                    continue;
                }
                addTaskSummary(queuePanel, task);
                shown++;
                if (shown == 3) {
                    break;
                }
            }
            if (shown == 0) {
                addPanelText(queuePanel, "All tasks are complete. Add a new priority when ready.",
                        13, false, R.color.apex_muted);
            }
        }
        addActionButton(queuePanel, "OPEN PLAN", () -> {
            selectedSection = 1;
            render();
        });
        addPanelToPage(queuePanel);

        LinearLayout deadlinesPanel = createPanel();
        addPanelHeading(deadlinesPanel, "UPCOMING DEADLINES");
        int upcoming = 0;
        long startOfToday = startOfDay(today);
        for (StudyTask task : tasks) {
            Long dueAt = task.getDueAtMillis();
            if (!task.isCompleted() && dueAt != null && dueAt >= startOfToday) {
                addPanelText(deadlinesPanel, task.getTitle() + "  ·  "
                                + DateFormat.getDateInstance(DateFormat.MEDIUM)
                                        .format(new Date(dueAt)),
                        13, false, R.color.apex_text);
                upcoming++;
                if (upcoming == 3) {
                    break;
                }
            }
        }
        if (upcoming == 0) {
            addPanelText(deadlinesPanel, "No upcoming task deadlines recorded.",
                    13, false, R.color.apex_muted);
        }
        addPanelToPage(deadlinesPanel);

        LinearLayout intelligencePanel = createPanel();
        addPanelHeading(intelligencePanel, "RECENT PERFORMANCE");
        List<TestRecord> recentTests = academicRepository.getTests();
        if (recentTests.isEmpty()) {
            addPanelText(intelligencePanel, "No assessments recorded yet.",
                    13, false, R.color.apex_muted);
        } else {
            for (int i = 0; i < Math.min(2, recentTests.size()); i++) {
                TestRecord test = recentTests.get(i);
                Double score = MasteryEngine.scorePercent(test);
                addPanelText(intelligencePanel, test.title + " · "
                                + (score == null ? "score not recorded"
                                : String.format(Locale.US, "%.1f%%", score))
                                + (test.independentlyVerified ? " · verified" : " · self-reported"),
                        13, false, R.color.apex_text);
            }
        }
        addPanelText(intelligencePanel, "AI recommendations are not connected.",
                12, false, R.color.apex_muted);
        addPanelToPage(intelligencePanel);
    }

    private void renderPlan() {
        addEyebrow("ACADEMIC ORGANISATION");
        addHeading("Study plan");
        addBody("Keep assignments and study priorities together. Changes are saved on this device.");

        LinearLayout taskPanel = createPanel();
        addPanelHeading(taskPanel, "TASKS");
        List<StudyTask> tasks = taskRepository.getAllTasks();
        if (tasks.isEmpty()) {
            addPanelText(taskPanel, "Your plan is clear. Add a task to start building your academic queue.",
                    14, false, R.color.apex_muted);
        } else {
            for (StudyTask task : tasks) {
                addTaskRow(taskPanel, task);
            }
        }
        addActionButton(taskPanel, "ADD TASK", this::showAddTaskDialog);
        addPanelToPage(taskPanel);

        LinearLayout taskSummary = createPanel();
        addPanelHeading(taskSummary, "DAILY / WEEKLY / REVISION QUEUE");
        for (String type : new String[]{"DAILY", "WEEKLY", "REVISION", "BACKLOG"}) {
            int pendingCount = 0;
            for (StudyTask task : tasks) {
                if (type.equals(task.getTaskType()) && !task.isCompleted()) {
                    pendingCount++;
                }
            }
            addPanelText(taskSummary, type + " · " + pendingCount + " pending",
                    13, false, R.color.apex_text);
        }
        addPanelToPage(taskSummary);

        renderSyllabusPanel();

        LinearLayout testPanel = createPanel();
        addPanelHeading(testPanel, "ASSESSMENTS");
        List<TestRecord> tests = academicRepository.getTests();
        if (tests.isEmpty()) {
            addPanelText(testPanel, "No test results recorded yet.",
                    13, false, R.color.apex_muted);
        } else {
            for (int i = 0; i < Math.min(3, tests.size()); i++) {
                TestRecord test = tests.get(i);
                Subject subject = getSubject(test.subjectId);
                Double score = MasteryEngine.scorePercent(test);
                addPanelText(testPanel, test.title + " · "
                                + (subject == null ? "Subject unavailable" : subject.name)
                                + (score == null ? " · score not recorded"
                                : String.format(Locale.US, " · %.1f%%", score)),
                        13, false, R.color.apex_text);
            }
        }
        addActionButton(testPanel, "RECORD TEST RESULT", this::showAddTestDialog);
        addPanelToPage(testPanel);

        LinearLayout notePanel = createPanel();
        addPanelHeading(notePanel, "PLANNER STATUS");
        addPanelText(notePanel,
                "Tasks, syllabus and assessments are stored locally. Adaptive schedule changes are not automated.",
                13, false, R.color.apex_muted);
        addPanelToPage(notePanel);
    }

    private void renderSyllabusPanel() {
        LinearLayout syllabus = createPanel();
        addPanelHeading(syllabus, "SYLLABUS · SUBJECT → CHAPTER → TOPIC → CONCEPT");
        List<Subject> subjects = academicRepository.getSubjects();
        if (subjects.isEmpty()) {
            addPanelText(syllabus, "Add a subject to begin organising your syllabus.",
                    13, false, R.color.apex_muted);
        }
        for (Subject subject : subjects) {
            addPanelText(syllabus, subject.name, 16, true, R.color.apex_text);
            for (Chapter chapter : academicRepository.getChapters(subject.id)) {
                Button chapterButton = new Button(this);
                chapterButton.setAllCaps(false);
                chapterButton.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                chapterButton.setText(chapter.name + "  ·  "
                        + chapter.syllabusStatus + " / " + chapter.understandingStatus
                        + "  ·  D" + chapter.difficulty + " / I" + chapter.importance
                        + "  ·  " + academicRepository.getTestsForChapter(chapter.id).size()
                        + " tests / " + academicRepository.getCompletedRevisionCount(chapter.id)
                        + " revisions");
                chapterButton.setTextColor(getColor(R.color.apex_ice));
                chapterButton.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                chapterButton.setOnClickListener(view -> showEditChapterDialog(chapter));
                syllabus.addView(chapterButton);
                for (Topic topic : academicRepository.getTopics(chapter.id)) {
                    Button topicButton = new Button(this);
                    topicButton.setAllCaps(false);
                    topicButton.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                    topicButton.setPadding(dp(18), 0, 0, 0);
                    topicButton.setText("TOPIC  ·  " + topic.name);
                    topicButton.setTextColor(getColor(R.color.apex_muted));
                    topicButton.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                    topicButton.setOnClickListener(v -> showEditTopicDialog(topic));
                    syllabus.addView(topicButton);
                    for (Concept concept : academicRepository.getConcepts(chapter.id)) {
                        if (topic.id == (concept.topicId == null ? -1 : concept.topicId)) {
                            Button conceptButton = new Button(this);
                            conceptButton.setAllCaps(false);
                            conceptButton.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                            conceptButton.setPadding(dp(32), 0, 0, 0);
                            conceptButton.setText("CONCEPT  ·  " + concept.name
                                    + "  ·  " + concept.masteryStatus);
                            conceptButton.setTextColor(getColor(R.color.apex_text));
                            conceptButton.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                            conceptButton.setOnClickListener(v -> showEditConceptDialog(concept));
                            syllabus.addView(conceptButton);
                        }
                    }
                }
                for (Concept concept : academicRepository.getConcepts(chapter.id)) {
                    if (concept.topicId == null) {
                        addPanelText(syllabus, "CONCEPT  ·  " + concept.name
                                        + "  ·  " + concept.masteryStatus,
                                12, false, R.color.apex_text);
                    }
                }
            }
        }
        addActionButton(syllabus, "ADD SUBJECT", this::showAddSubjectDialog);
        addActionButton(syllabus, "ADD CHAPTER", this::showAddChapterDialog);
        addActionButton(syllabus, "ADD TOPIC", this::showAddTopicDialog);
        addActionButton(syllabus, "ADD CONCEPT", this::showAddConceptDialog);
        addPanelToPage(syllabus);
    }

    private void renderStatusPage(String title, String message) {
        addEyebrow("APEX MODULE");
        addHeading(title);

        LinearLayout panel = createPanel();
        addPanelHeading(panel, "CURRENT AVAILABILITY");
        addPanelText(panel, message, 14, false, R.color.apex_text);
        addPanelToPage(panel);
    }

    private void renderVeritas() {
        addEyebrow("ACADEMIC EVIDENCE");
        addHeading("VERITAS");
        addBody("Evidence records support progress estimates. Study activity and demonstrated understanding remain distinct.");

        LinearLayout summary = createPanel();
        addPanelHeading(summary, "CONFIDENCE MODEL");
        addPanelText(summary, "LOW · self-report or activity only", 13, false, R.color.apex_muted);
        addPanelText(summary, "MODERATE · session with recall check or identifiable work", 13, false, R.color.apex_ice);
        addPanelText(summary, "HIGH · independently verified assessment or submission", 13, false, R.color.apex_text);
        addPanelText(summary, "No OCR, handwriting analysis, or cloud AI is connected.",
                12, false, R.color.apex_muted);
        addPanelText(summary, "AI provider status: offline interface only; no generated analysis.",
                12, false, R.color.apex_muted);
        addPanelToPage(summary);

        LinearLayout controls = createPanel();
        addPanelHeading(controls, "CAPTURE STUDY EVIDENCE");
        addPanelText(controls, "Link a real session to a chapter. A recall check raises confidence to moderate; it does not claim mastery.",
                13, false, R.color.apex_muted);
        addActionButton(controls, "RECORD STUDY EVIDENCE", this::showStudyEvidenceDialog);
        addPanelToPage(controls);

        LinearLayout evidencePanel = createPanel();
        addPanelHeading(evidencePanel, "RECENT EVIDENCE");
        List<AcademicEvidence> evidence = academicRepository.getEvidence();
        if (evidence.isEmpty()) {
            addPanelText(evidencePanel, "No academic evidence recorded.",
                    13, false, R.color.apex_muted);
        }
        for (int i = 0; i < Math.min(12, evidence.size()); i++) {
            AcademicEvidence item = evidence.get(i);
            String chapter = item.chapterId == null ? "No chapter linked"
                    : getChapterName(item.chapterId);
            addPanelText(evidencePanel,
                    item.evidenceType + " · " + item.confidence + " · "
                            + item.verificationStatus + " · " + chapter
                            + "\n" + item.evidenceSummary,
                    13, false, R.color.apex_text);
            Button revise = new Button(this);
            revise.setAllCaps(false);
            revise.setText("CORRECT EVIDENCE CLASSIFICATION");
            revise.setTextColor(getColor(R.color.apex_ice));
            revise.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            revise.setOnClickListener(view -> showReclassifyEvidenceDialog(item));
            evidencePanel.addView(revise);
        }
        addPanelToPage(evidencePanel);

        LinearLayout masteryPanel = createPanel();
        addPanelHeading(masteryPanel, "CONCEPT MASTERY");
        for (String status : new String[]{
                MasteryEngine.UNASSESSED, MasteryEngine.INTRODUCED,
                MasteryEngine.DEVELOPING, MasteryEngine.CONSISTENT,
                MasteryEngine.MASTERED}) {
            addPanelText(masteryPanel, status + "  ·  "
                            + academicRepository.getConceptCount(status),
                    13, false, R.color.apex_text);
        }
        int conceptsShown = 0;
        for (Concept concept : academicRepository.getConcepts()) {
            if (conceptsShown == 5) break;
            List<com.apex.data.entities.MasteryHistory> history =
                    academicRepository.getMasteryHistory(concept.id);
            String trendText = concept.name + " · " + concept.masteryStatus;
            if (history.size() > 1) {
                trendText += " · " + history.get(1).masteryStatus
                        + " → " + history.get(0).masteryStatus;
            }
            addPanelText(masteryPanel, trendText, 12, false, R.color.apex_muted);
            conceptsShown++;
        }
        if (conceptsShown == 0) {
            addPanelText(masteryPanel, "Add syllabus concepts to begin tracking concept-level evidence.",
                    12, false, R.color.apex_muted);
        }
        addPanelText(masteryPanel,
                "MASTERED requires at least three independently verified assessments at 85%+ spanning at least seven days.",
                12, false, R.color.apex_muted);
        addPanelToPage(masteryPanel);
    }

    private void renderStats() {
        addEyebrow("ACADEMIC ANALYTICS");
        addHeading("Evidence, not estimates");
        addBody("Every value below comes from records stored on this device. Missing data is left unscored.");

        List<StudySession> sessions = focusRepository.getRecentSessions();
        long focusedMillis = 0;
        for (StudySession session : sessions) focusedMillis += session.activeElapsedMillis;
        LinearLayout study = createPanel();
        addPanelHeading(study, "RECENT FOCUS");
        addPanelText(study, formatDurationMillis(focusedMillis)
                        + " across " + sessions.size() + " recorded sessions",
                16, true, R.color.apex_text);
        addPanelText(study, "Recent-session window is limited to the latest 30 records.",
                12, false, R.color.apex_muted);
        addPanelToPage(study);

        Calendar rangeStart = Calendar.getInstance();
        rangeStart.set(Calendar.HOUR_OF_DAY, 0);
        rangeStart.set(Calendar.MINUTE, 0);
        rangeStart.set(Calendar.SECOND, 0);
        rangeStart.set(Calendar.MILLISECOND, 0);
        rangeStart.add(Calendar.DAY_OF_YEAR, -6);
        Calendar rangeEnd = (Calendar) rangeStart.clone();
        rangeEnd.add(Calendar.DAY_OF_YEAR, 7);
        List<StudySession> weekSessions = focusRepository.getCompletedBetween(
                rangeStart.getTimeInMillis(), rangeEnd.getTimeInMillis());
        LinearLayout trend = createPanel();
        addPanelHeading(trend, "DAILY FOCUS · LAST 7 DAYS");
        for (int offset = 0; offset < 7; offset++) {
            Calendar day = (Calendar) rangeStart.clone();
            day.add(Calendar.DAY_OF_YEAR, offset);
            Calendar nextDayCalendar = (Calendar) day.clone();
            nextDayCalendar.add(Calendar.DAY_OF_YEAR, 1);
            long dayMillis = 0;
            for (StudySession session : weekSessions) {
                if (session.endedAtMillis >= day.getTimeInMillis()
                        && session.endedAtMillis < nextDayCalendar.getTimeInMillis()) {
                    dayMillis += session.activeElapsedMillis;
                }
            }
            addPanelText(trend, DateFormat.getDateInstance(DateFormat.MEDIUM)
                            .format(day.getTime()) + " · " + formatDurationMillis(dayMillis),
                    13, false, R.color.apex_text);
        }
        addPanelToPage(trend);

        LinearLayout subjectTime = createPanel();
        addPanelHeading(subjectTime, "SUBJECT STUDY DISTRIBUTION");
        boolean hasSubjectTime = false;
        for (Subject subject : academicRepository.getSubjects()) {
            long subjectMillis = 0;
            for (StudySession session : sessions) {
                if (session.subjectId != null && session.subjectId == subject.id
                        && session.completed) {
                    subjectMillis += session.activeElapsedMillis;
                }
            }
            if (subjectMillis == 0) continue;
            hasSubjectTime = true;
            addPanelText(subjectTime, subject.name + " · "
                            + formatDurationMillis(subjectMillis)
                            + " in recent sessions",
                    13, false, R.color.apex_text);
        }
        if (!hasSubjectTime) {
            addPanelText(subjectTime,
                    "No completed task-linked focus sessions are available by subject.",
                    13, false, R.color.apex_muted);
        }
        addPanelToPage(subjectTime);

        List<Chapter> chapters = academicRepository.getChapters();
        int complete = 0;
        for (Chapter chapter : chapters) {
            if ("COMPLETED".equals(chapter.syllabusStatus)) complete++;
        }
        LinearLayout syllabus = createPanel();
        addPanelHeading(syllabus, "SYLLABUS COMPLETION");
        addPanelText(syllabus, chapters.isEmpty() ? "No chapters recorded"
                        : complete + " / " + chapters.size() + " chapters completed",
                15, true, R.color.apex_text);
        for (Subject subject : academicRepository.getSubjects()) {
            List<Chapter> subjectChapters = academicRepository.getChapters(subject.id);
            int subjectComplete = 0;
            for (Chapter chapter : subjectChapters) {
                if ("COMPLETED".equals(chapter.syllabusStatus)) subjectComplete++;
            }
            addPanelText(syllabus, subject.name + " · " + subjectComplete
                            + " / " + subjectChapters.size(),
                    13, false, R.color.apex_muted);
        }
        addPanelToPage(syllabus);

        List<TestRecord> tests = academicRepository.getTests();
        LinearLayout performance = createPanel();
        addPanelHeading(performance, "TEST PERFORMANCE");
        int scored = 0;
        for (TestRecord test : tests) {
            Double score = MasteryEngine.scorePercent(test);
            if (score == null) continue;
            scored++;
            Subject subject = getSubject(test.subjectId);
            addPanelText(performance, test.title + " · "
                            + (subject == null ? "Subject unavailable" : subject.name)
                            + String.format(Locale.US, " · %.1f%%", score)
                            + (test.independentlyVerified ? " · VERIFIED" : " · SELF-REPORTED"),
                    13, false, R.color.apex_text);
        }
        if (scored == 0) {
            addPanelText(performance, "No scored test results; no performance estimate is available.",
                    13, false, R.color.apex_muted);
        }
        addPanelToPage(performance);

        LinearLayout subjectPerformance = createPanel();
        addPanelHeading(subjectPerformance, "SUBJECT PERFORMANCE / WEAK AREAS");
        int subjectsWithScores = 0;
        for (Subject subject : academicRepository.getSubjects()) {
            List<TestRecord> subjectTests = new java.util.ArrayList<>();
            for (TestRecord test : tests) {
                if (test.subjectId == subject.id
                        && MasteryEngine.scorePercent(test) != null) {
                    subjectTests.add(test);
                }
            }
            if (subjectTests.isEmpty()) continue;
            double sum = 0;
            for (TestRecord test : subjectTests) {
                sum += MasteryEngine.scorePercent(test);
            }
            double average = sum / subjectTests.size();
            addPanelText(subjectPerformance, subject.name
                            + String.format(Locale.US, " · %.1f%% average · %d tests",
                            average, subjectTests.size())
                            + (average < 70 ? " · REVISION PRIORITY" : ""),
                    13, false, average < 70 ? R.color.apex_orange : R.color.apex_text);
            subjectsWithScores++;
        }
        if (subjectsWithScores == 0) {
            addPanelText(subjectPerformance, "No scored tests by subject yet.",
                    13, false, R.color.apex_muted);
        }
        addPanelToPage(subjectPerformance);

        LinearLayout weakChapters = createPanel();
        addPanelHeading(weakChapters, "CHAPTER PERFORMANCE");
        int chaptersWithScores = 0;
        for (Chapter chapter : chapters) {
            List<TestRecord> chapterTests = academicRepository.getTestsForChapter(chapter.id);
            double sum = 0;
            int count = 0;
            for (TestRecord test : chapterTests) {
                Double score = MasteryEngine.scorePercent(test);
                if (score != null) {
                    sum += score;
                    count++;
                }
            }
            if (count == 0) continue;
            chaptersWithScores++;
            double average = sum / count;
            addPanelText(weakChapters, chapter.name
                            + String.format(Locale.US, " · %.1f%% · %d assessments",
                            average, count)
                            + (average < 70 ? " · REVIEW" : ""),
                    13, false, average < 70 ? R.color.apex_orange : R.color.apex_text);
        }
        if (chaptersWithScores == 0) {
            addPanelText(weakChapters, "No chapter-linked scored assessments yet.",
                    13, false, R.color.apex_muted);
        }
        addPanelToPage(weakChapters);

        LinearLayout weaknesses = createPanel();
        addPanelHeading(weaknesses, "RECURRING MISTAKES");
        List<MistakeRecordDao.MistakeCount> counts = academicRepository.getMistakeCounts();
        if (counts.isEmpty()) {
            addPanelText(weaknesses, "No mistake categories recorded yet.",
                    13, false, R.color.apex_muted);
        }
        for (MistakeRecordDao.MistakeCount count : counts) {
            addPanelText(weaknesses, count.category + " · " + count.count,
                    13, false, R.color.apex_text);
        }
        addPanelToPage(weaknesses);

        LinearLayout revision = createPanel();
        addPanelHeading(revision, "REVISION & EVIDENCE");
        addPanelText(revision, "Completed revisions: "
                        + countCompletedRevisions(),
                13, false, R.color.apex_text);
        int low = 0, moderate = 0, high = 0;
        for (AcademicEvidence item : academicRepository.getEvidence()) {
            if ("HIGH".equals(item.confidence)) high++;
            else if ("MODERATE".equals(item.confidence)) moderate++;
            else low++;
        }
        addPanelText(revision, "Confidence · HIGH " + high + " / MODERATE "
                        + moderate + " / LOW " + low,
                13, false, R.color.apex_text);
        addPanelText(revision, "Mastery status counts are available in VERITAS.",
                12, false, R.color.apex_muted);
        addPanelToPage(revision);
    }

    private int countCompletedRevisions() {
        return academicRepository.getCompletedRevisionCount();
    }

    private String getChapterName(long chapterId) {
        for (Chapter chapter : academicRepository.getChapters()) {
            if (chapter.id == chapterId) return chapter.name;
        }
        return "Chapter unavailable";
    }

    private void renderFocus() {
        addEyebrow("FOCUS ENGINE");
        addHeading("Current session");

        LinearLayout timerPanel = createPanel();
        addPanelHeading(timerPanel, "COUNTDOWN");
        focusTimerView = addPanelText(timerPanel, "25:00", 52, true, R.color.apex_text);
        focusStatusView = addPanelText(timerPanel, "READY", 12, true, R.color.apex_ice);
        timerPanel.addView(createFocusControls());
        addPanelToPage(timerPanel);

        LinearLayout profilePanel = createPanel();
        addPanelHeading(profilePanel, "FOCUS PROFILE");
        addProfileButton(profilePanel, "FOCUS MODE",
                "Study only approved apps. Interruption detection is consent-based.");
        addProfileButton(profilePanel, "LECTURE MODE",
                "Approved learning resources; not a claim that Shorts can be distinguished.");
        addProfileButton(profilePanel, "RECOVERY MODE",
                "Timed break with a manual return to the next study session.");
        addActionButton(profilePanel, "CONFIGURE SESSION", this::showFocusDurationDialog);
        addPanelToPage(profilePanel);

        LinearLayout todayPanel = createPanel();
        addPanelHeading(todayPanel, "TODAY");
        List<StudySession> todaySessions = focusRepository.getCompletedToday();
        long totalMillis = 0;
        for (StudySession session : todaySessions) {
            totalMillis += session.activeElapsedMillis;
        }
        addPanelText(todayPanel, formatDurationMillis(totalMillis) + " focused",
                18, true, R.color.apex_text);
        addPanelText(todayPanel, todaySessions.size()
                        + (todaySessions.size() == 1 ? " completed session" : " completed sessions"),
                13, false, R.color.apex_muted);
        addPanelToPage(todayPanel);

        LinearLayout monitorPanel = createPanel();
        addPanelHeading(monitorPanel, "DISTRACTION MONITOR");
        if (!hasUsageAccess()) {
            addPanelText(monitorPanel,
                    "Usage Access is off. Enable it to identify the foreground app during a session.",
                    13, false, R.color.apex_orange);
            addActionButton(monitorPanel, "OPEN USAGE ACCESS SETTINGS",
                    () -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        } else {
            addPanelText(monitorPanel,
                    "Usage Access is enabled. App opens are interruptions, not evidence of study.",
                    13, false, R.color.apex_text);
        }
        addPanelText(monitorPanel,
                "Safety: emergency calling, device settings and essential system functions are never blocked.",
                12, false, R.color.apex_muted);
        addPanelText(monitorPanel,
                "This module does not claim to block Shorts inside official YouTube or to read learning activity.",
                12, false, R.color.apex_muted);
        addPanelToPage(monitorPanel);

        LinearLayout historyPanel = createPanel();
        addPanelHeading(historyPanel, "SESSION HISTORY");
        List<StudySession> recent = focusRepository.getRecentSessions();
        if (recent.isEmpty()) {
            addPanelText(historyPanel, "No focus sessions recorded.",
                    13, false, R.color.apex_muted);
        } else {
            int shown = 0;
            for (StudySession session : recent) {
                if (shown == 5) {
                    break;
                }
                String status = session.completed ? "COMPLETED" : session.state;
                addPanelText(historyPanel, formatDurationMillis(session.activeElapsedMillis)
                                + "  ·  " + session.profile + "  ·  " + status,
                        13, false, R.color.apex_text);
                shown++;
            }
        }
        addPanelToPage(historyPanel);

        refreshFocusTimer();
        focusHandler.removeCallbacks(focusTicker);
        focusHandler.post(focusTicker);
    }

    private LinearLayout createFocusControls() {
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);

        Button start = new Button(this);
        start.setAllCaps(false);
        start.setText("START");
        start.setTextColor(getColor(R.color.apex_text));
        start.setBackgroundResource(R.drawable.primary_button_background);
        start.setOnClickListener(view -> startFocusSession());

        Button pause = new Button(this);
        pause.setAllCaps(false);
        pause.setText("PAUSE");
        pause.setTextColor(getColor(R.color.apex_ice));
        pause.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        pause.setOnClickListener(view -> togglePauseFocus());

        Button end = new Button(this);
        end.setAllCaps(false);
        end.setText("END");
        end.setTextColor(getColor(R.color.apex_orange));
        end.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        end.setOnClickListener(view -> endFocusSession(false));

        controls.addView(start, new LinearLayout.LayoutParams(
                0, dp(48), 1));
        controls.addView(pause, new LinearLayout.LayoutParams(
                0, dp(48), 1));
        controls.addView(end, new LinearLayout.LayoutParams(
                0, dp(48), 1));
        return controls;
    }

    private void addProfileButton(LinearLayout panel, String title, String description) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(title);
        button.setTextColor(getColor(R.color.apex_text));
        button.setTextSize(13);
        button.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setOnClickListener(view -> {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                    .putString(PREF_FOCUS_PROFILE, title)
                    .apply();
            if (focusStatusView != null) {
                refreshFocusTimer();
            }
        });
        row.addView(button);
        row.addView(createText(description, 12, R.color.apex_muted, false));
        panel.addView(row);
        addDivider(panel);
    }

    private void showFocusDurationDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setSingleLine(true);
        int minutes = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getInt(PREF_FOCUS_DURATION, DEFAULT_FOCUS_MINUTES);
        input.setText(Integer.toString(minutes));
        input.setSelection(input.getText().length());
        LinearLayout container = new LinearLayout(this);
        container.setPadding(dp(24), dp(8), dp(24), 0);
        container.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Session duration")
                .setMessage("Choose 5 to 180 minutes.")
                .setView(container)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    int value;
                    try {
                        value = Integer.parseInt(input.getText().toString().trim());
                    } catch (NumberFormatException exception) {
                        input.setError("Enter a valid duration");
                        return;
                    }
                    if (value < 5 || value > 180) {
                        input.setError("Choose 5 to 180 minutes");
                        return;
                    }
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                            .putInt(PREF_FOCUS_DURATION, value)
                            .apply();
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void startFocusSession() {
        android.content.SharedPreferences prefs =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String state = prefs.getString(PREF_FOCUS_STATE, "READY");
        if ("RUNNING".equals(state) || "PAUSED".equals(state)) {
            if ("PAUSED".equals(state)) {
                togglePauseFocus();
            }
            return;
        }
        int minutes = prefs.getInt(PREF_FOCUS_DURATION, DEFAULT_FOCUS_MINUTES);
        String profile = prefs.getString(PREF_FOCUS_PROFILE, "FOCUS MODE");
        StudyTask linkedTask = null;
        if (prefs.contains(PREF_FOCUS_TASK_ID)) {
            long taskId = prefs.getLong(PREF_FOCUS_TASK_ID, -1);
            linkedTask = taskRepository.getTask(taskId);
            if (linkedTask == null) {
                prefs.edit().remove(PREF_FOCUS_TASK_ID).apply();
                showMessage("Task unavailable",
                        "The selected task was removed. Start a general focus session instead.");
                return;
            }
        }
        StudySession session = focusRepository.startSession(
                minutes * 60 * 1000, profile);
        if (linkedTask != null) {
            focusRepository.associateSessionWithTask(session.id, linkedTask);
            taskRepository.associateSession(linkedTask.getId(), session.id);
            prefs.edit().remove(PREF_FOCUS_TASK_ID).apply();
        }
        prefs.edit()
                .putString(PREF_FOCUS_SESSION_ID, session.id)
                .putString(PREF_FOCUS_STATE, "RUNNING")
                .putString(PREF_FOCUS_PROFILE, profile)
                .putInt(PREF_FOCUS_PLANNED, session.plannedDurationMillis)
                .putLong(PREF_FOCUS_ACCUMULATED, 0)
                .putLong(PREF_FOCUS_RUNNING_SINCE, System.currentTimeMillis())
                .remove(PREF_FOCUS_PAUSED_AT)
                .apply();
        refreshFocusTimer();
    }

    private void togglePauseFocus() {
        android.content.SharedPreferences prefs =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String state = prefs.getString(PREF_FOCUS_STATE, "READY");
        long now = System.currentTimeMillis();
        if ("RUNNING".equals(state)) {
            long accumulated = prefs.getLong(PREF_FOCUS_ACCUMULATED, 0);
            long runningSince = prefs.getLong(PREF_FOCUS_RUNNING_SINCE, now);
            long elapsed = FocusTimerCalculator.elapsedActiveMillis(
                    accumulated, runningSince, null, now);
            prefs.edit()
                    .putString(PREF_FOCUS_STATE, "PAUSED")
                    .putLong(PREF_FOCUS_ACCUMULATED, elapsed)
                    .putLong(PREF_FOCUS_PAUSED_AT, now)
                    .remove(PREF_FOCUS_RUNNING_SINCE)
                    .apply();
            updateStoredSession(elapsed, "PAUSED", false, false);
        } else if ("PAUSED".equals(state)) {
            prefs.edit()
                    .putString(PREF_FOCUS_STATE, "RUNNING")
                    .putLong(PREF_FOCUS_RUNNING_SINCE, now)
                    .remove(PREF_FOCUS_PAUSED_AT)
                    .apply();
            updateStoredSession(prefs.getLong(PREF_FOCUS_ACCUMULATED, 0),
                    "RUNNING", false, false);
        }
        refreshFocusTimer();
    }

    private void endFocusSession(boolean completed) {
        android.content.SharedPreferences prefs =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String profile = prefs.getString(PREF_FOCUS_PROFILE, "FOCUS MODE");
        String sessionId = prefs.getString(PREF_FOCUS_SESSION_ID, null);
        if (sessionId == null) {
            prefs.edit().putString(PREF_FOCUS_STATE, "READY").apply();
            refreshFocusTimer();
            return;
        }
        long elapsed = getCurrentElapsedMillis(prefs);
        StudySession session = focusRepository.getById(sessionId);
        if (session != null) {
            session.activeElapsedMillis = elapsed;
            session.endedAtMillis = System.currentTimeMillis();
            session.state = completed ? "COMPLETED" : "ENDED";
            session.completed = completed;
            focusRepository.updateSession(session);
            academicRepository.recordFocusSessionEvidence(session);
        }
        prefs.edit()
                .putString(PREF_FOCUS_STATE, "READY")
                .putLong(PREF_FOCUS_ACCUMULATED, 0)
                .remove(PREF_FOCUS_RUNNING_SINCE)
                .remove(PREF_FOCUS_PAUSED_AT)
                .remove(PREF_FOCUS_SESSION_ID)
                .apply();
        if (completed && "RECOVERY MODE".equals(profile)) {
            prefs.edit()
                    .putString(PREF_FOCUS_PROFILE, "FOCUS MODE")
                    .apply();
            refreshFocusTimer();
            startFocusSession();
            return;
        }
        refreshFocusTimer();
        render();
    }

    private void updateStoredSession(long elapsed, String state,
                                     boolean completed, boolean endSession) {
        android.content.SharedPreferences prefs =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String sessionId = prefs.getString(PREF_FOCUS_SESSION_ID, null);
        if (sessionId == null) {
            return;
        }
        StudySession session = focusRepository.getById(sessionId);
        if (session == null) {
            return;
        }
        session.activeElapsedMillis = elapsed;
        session.state = state;
        session.completed = completed;
        if (endSession) {
            session.endedAtMillis = System.currentTimeMillis();
        }
        focusRepository.updateSession(session);
    }

    private void refreshFocusTimer() {
        if (focusTimerView == null || focusStatusView == null) {
            return;
        }
        android.content.SharedPreferences prefs =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String state = prefs.getString(PREF_FOCUS_STATE, "READY");
        if ("READY".equals(state)) {
            int minutes = prefs.getInt(PREF_FOCUS_DURATION, DEFAULT_FOCUS_MINUTES);
            focusTimerView.setText(String.format(Locale.US, "%02d:00", minutes));
            focusStatusView.setText("READY");
            return;
        }
        long elapsed = getCurrentElapsedMillis(prefs);
        int planned = prefs.getInt(PREF_FOCUS_PLANNED,
                prefs.getInt(PREF_FOCUS_DURATION, DEFAULT_FOCUS_MINUTES) * 60 * 1000);
        long remaining = FocusTimerCalculator.remainingMillis(planned, elapsed);
        long seconds = (remaining + 999) / 1000;
        long minutes = seconds / 60;
        long secondRemainder = seconds % 60;
        focusTimerView.setText(String.format(Locale.US,
                "%02d:%02d", minutes, secondRemainder));
        focusStatusView.setText(state);

        if (remaining == 0 && "RUNNING".equals(state)) {
            endFocusSession(true);
        }
    }

    private long getCurrentElapsedMillis(android.content.SharedPreferences prefs) {
        long accumulated = prefs.getLong(PREF_FOCUS_ACCUMULATED, 0);
        Long runningSince = null;
        if (prefs.contains(PREF_FOCUS_RUNNING_SINCE)) {
            runningSince = prefs.getLong(PREF_FOCUS_RUNNING_SINCE, 0);
        }
        Long pausedAt = null;
        if (prefs.contains(PREF_FOCUS_PAUSED_AT)) {
            pausedAt = prefs.getLong(PREF_FOCUS_PAUSED_AT, 0);
        }
        return FocusTimerCalculator.elapsedActiveMillis(
                accumulated, runningSince, pausedAt, System.currentTimeMillis());
    }

    private boolean hasUsageAccess() {
        AppOpsManager appOps = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
        if (appOps == null) {
            return false;
        }
        int mode = appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private void monitorForegroundApp() {
        android.content.SharedPreferences prefs =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        if (!"RUNNING".equals(prefs.getString(PREF_FOCUS_STATE, "READY"))
                || !hasUsageAccess()) {
            return;
        }
        UsageStatsManager usageStats =
                (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        if (usageStats == null) {
            return;
        }
        long now = System.currentTimeMillis();
        UsageEvents events = usageStats.queryEvents(now - 10_000, now);
        String foregroundPackage = null;
        UsageEvents.Event event = new UsageEvents.Event();
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                foregroundPackage = event.getPackageName();
            }
        }
        if (foregroundPackage == null || isAlwaysAllowedForegroundApp(foregroundPackage)) {
            return;
        }
        String sessionId = prefs.getString(PREF_FOCUS_SESSION_ID, null);
        if (sessionId != null) {
            StudySession session = focusRepository.getById(sessionId);
            if (session != null) {
                session.interruptionCount++;
                focusRepository.updateSession(session);
                focusRepository.recordDistraction(
                        sessionId, foregroundPackage, "FOREGROUND_DETECTED");
            }
        }
        Intent blockingIntent = new Intent(this, BlockingActivity.class);
        blockingIntent.putExtra(BlockingActivity.EXTRA_PACKAGE, foregroundPackage);
        blockingIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(blockingIntent);
    }

    private boolean isAlwaysAllowedForegroundApp(String packageName) {
        if (packageName == null) {
            return true;
        }
        return packageName.equals(getPackageName())
                || packageName.startsWith("com.android.systemui")
                || packageName.startsWith("com.android.settings")
                || packageName.contains("launcher")
                || packageName.contains("dialer")
                || packageName.contains("telecom")
                || packageName.equals("com.google.android.dialer");
    }

    private String formatDurationMillis(long millis) {
        long minutes = millis / 60_000;
        long seconds = (millis / 1000) % 60;
        if (minutes == 0) {
            return seconds + " sec";
        }
        return minutes + " min";
    }

    private void addTaskSummary(LinearLayout panel, StudyTask task) {
        String due = task.getDueAtMillis() == null
                ? "No due date"
                : "Due " + DateFormat.getDateInstance(DateFormat.MEDIUM)
                        .format(new Date(task.getDueAtMillis()));
        Subject subject = task.getSubjectId() == null ? null : getSubject(task.getSubjectId());
        String association = subject == null ? "" : " · " + subject.name;
        if (task.getChapterId() != null) {
            association += " / " + getChapterName(task.getChapterId());
        }
        addPanelText(panel, task.getTitle() + "\n" + due + association
                        + " · " + task.getPriority() + " · " + task.getTaskType(),
                14, false, R.color.apex_text);
    }

    private void addTaskRow(LinearLayout panel, StudyTask task) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        LinearLayout taskDetails = new LinearLayout(this);
        taskDetails.setOrientation(LinearLayout.VERTICAL);
        TextView title = createText(task.getTitle(), 15,
                task.isCompleted() ? R.color.apex_muted : R.color.apex_text,
                !task.isCompleted());
        taskDetails.addView(title);

        String due = task.getDueAtMillis() == null
                ? "No due date"
                : "Due " + DateFormat.getDateInstance(DateFormat.MEDIUM)
                        .format(new Date(task.getDueAtMillis()));
        taskDetails.addView(createText(due, 12, R.color.apex_muted, false));
        String details = task.getPriority() + " · " + task.getTaskType();
        if (task.getEstimatedDurationMillis() > 0) {
            details += " · " + formatDurationMillis(task.getEstimatedDurationMillis()) + " estimate";
        }
        taskDetails.addView(createText(details, 11, R.color.apex_muted, false));
        row.addView(taskDetails, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        if (!task.isCompleted()) {
            Button focusTask = new Button(this);
            focusTask.setAllCaps(false);
            focusTask.setText("STUDY");
            focusTask.setTextSize(10);
            focusTask.setTextColor(getColor(R.color.apex_ice));
            focusTask.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            focusTask.setOnClickListener(view -> {
                String currentState = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        .getString(PREF_FOCUS_STATE, "READY");
                if ("RUNNING".equals(currentState) || "PAUSED".equals(currentState)) {
                    showMessage("Focus session in progress",
                            "End the current session before starting a task-linked session.");
                    return;
                }
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                        .putLong(PREF_FOCUS_TASK_ID, task.getId())
                        .apply();
                selectedSection = 2;
                render();
                startFocusSession();
            });
            row.addView(focusTask, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
        }

        Button completion = new Button(this);
        completion.setAllCaps(false);
        completion.setText(task.isCompleted() ? "DONE" : "MARK DONE");
        completion.setTextSize(10);
        completion.setTextColor(getColor(task.isCompleted()
                ? R.color.apex_muted : R.color.apex_ice));
        completion.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        completion.setOnClickListener(view -> {
            taskRepository.setCompleted(task.getId(), !task.isCompleted());
            render();
        });
        row.addView(completion, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));

        Button delete = new Button(this);
        delete.setAllCaps(false);
        delete.setText("REMOVE");
        delete.setTextSize(10);
        delete.setTextColor(getColor(R.color.apex_muted));
        delete.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        delete.setOnClickListener(view -> new AlertDialog.Builder(this)
                .setTitle("Remove task?")
                .setMessage("“" + task.getTitle() + "” will be removed from this device.")
                .setNegativeButton("KEEP", null)
                .setPositiveButton("REMOVE", (dialog, which) -> {
                    taskRepository.deleteTask(task.getId());
                    render();
                })
                .show());
        row.addView(delete, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));

        panel.addView(row);
        addDivider(panel);
    }

    private void ensureDefaultSubjects() {
        List<Subject> subjects = academicRepository.getSubjects();
        if (!subjects.isEmpty()) {
            return;
        }
        academicRepository.addSubject("Physics");
        academicRepository.addSubject("Chemistry");
        academicRepository.addSubject("Mathematics");
    }

    private Subject getSubject(long subjectId) {
        for (Subject subject : academicRepository.getSubjects()) {
            if (subject.id == subjectId) return subject;
        }
        return null;
    }

    private Spinner createSpinner(List<String> labels) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return spinner;
    }

    private LinearLayout createForm() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(8), dp(24), 0);
        return form;
    }

    private EditText createInput(String hint, int inputType) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setInputType(inputType);
        return input;
    }

    private void showAddSubjectDialog() {
        EditText name = createInput("Subject name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout form = createForm();
        form.addView(name);
        showSaveDialog("Add subject", form, () -> {
            academicRepository.addSubject(name.getText().toString());
            render();
        }, name);
    }

    private void showAddChapterDialog() {
        List<Subject> subjects = academicRepository.getSubjects();
        if (subjects.isEmpty()) {
            showMessage("Add a subject first", "A chapter must belong to a subject.");
            return;
        }
        EditText name = createInput("Chapter name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        Spinner subjectSpinner = createSpinner(subjectLabels(subjects));
        Spinner difficulty = createSpinner(java.util.Arrays.asList(
                "Difficulty 1 · Introductory", "Difficulty 2", "Difficulty 3",
                "Difficulty 4", "Difficulty 5 · Advanced"));
        Spinner importance = createSpinner(java.util.Arrays.asList(
                "Importance 1", "Importance 2", "Importance 3",
                "Importance 4", "Importance 5"));
        LinearLayout form = createForm();
        form.addView(name);
        form.addView(subjectSpinner);
        form.addView(difficulty);
        form.addView(importance);
        showSaveDialog("Add chapter", form, () -> {
            Subject subject = subjects.get(subjectSpinner.getSelectedItemPosition());
            academicRepository.addChapter(subject.id, name.getText().toString(),
                    difficulty.getSelectedItemPosition() + 1,
                    importance.getSelectedItemPosition() + 1);
            render();
        }, name);
    }

    private void showAddTopicDialog() {
        List<Chapter> chapters = academicRepository.getChapters();
        if (chapters.isEmpty()) {
            showMessage("Add a chapter first", "A topic must belong to a chapter.");
            return;
        }
        EditText name = createInput("Topic name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        Spinner chapterSpinner = createSpinner(chapterLabels(chapters));
        LinearLayout form = createForm();
        form.addView(name);
        form.addView(chapterSpinner);
        showSaveDialog("Add topic", form, () -> {
            Chapter chapter = chapters.get(chapterSpinner.getSelectedItemPosition());
            academicRepository.addTopic(chapter.id, name.getText().toString());
            render();
        }, name);
    }

    private void showAddConceptDialog() {
        List<Chapter> chapters = academicRepository.getChapters();
        if (chapters.isEmpty()) {
            showMessage("Add a chapter first", "A concept must belong to a chapter.");
            return;
        }
        EditText name = createInput("Concept name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        Spinner chapterSpinner = createSpinner(chapterLabels(chapters));
        Spinner topicSpinner = createSpinner(java.util.Collections.singletonList(
                "No topic selected"));
        chapterSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent,
                                       View view, int position, long id) {
                List<Topic> topics = academicRepository.getTopics(chapters.get(position).id);
                List<String> labels = new java.util.ArrayList<>();
                labels.add("No topic selected");
                for (Topic topic : topics) labels.add(topic.name);
                topicSpinner.setAdapter(new ArrayAdapter<>(MainActivity.this,
                        android.R.layout.simple_spinner_item, labels));
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
        LinearLayout form = createForm();
        form.addView(name);
        form.addView(chapterSpinner);
        form.addView(topicSpinner);
        showSaveDialog("Add concept", form, () -> {
            Chapter chapter = chapters.get(chapterSpinner.getSelectedItemPosition());
            List<Topic> topics = academicRepository.getTopics(chapter.id);
            int topicPosition = topicSpinner.getSelectedItemPosition();
            Long topicId = topicPosition > 0
                    ? topics.get(topicPosition - 1).id : null;
            academicRepository.addConcept(chapter.id, topicId, name.getText().toString());
            render();
        }, name);
    }

    private List<String> subjectLabels(List<Subject> subjects) {
        List<String> labels = new java.util.ArrayList<>();
        for (Subject subject : subjects) labels.add(subject.name);
        return labels;
    }

    private List<String> chapterLabels(List<Chapter> chapters) {
        List<String> labels = new java.util.ArrayList<>();
        for (Chapter chapter : chapters) {
            Subject subject = getSubject(chapter.subjectId);
            labels.add((subject == null ? "Subject" : subject.name) + " · " + chapter.name);
        }
        return labels;
    }

    private void showSaveDialog(String title, View content, Runnable save, EditText requiredInput) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(content)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    if (requiredInput.getText().toString().trim().isEmpty()) {
                        requiredInput.setError("This field is required");
                        return;
                    }
                    try {
                        save.run();
                        dialog.dismiss();
                    } catch (IllegalArgumentException exception) {
                        requiredInput.setError(exception.getMessage());
                    }
                }));
        dialog.show();
    }

    private void showEditChapterDialog(Chapter chapter) {
        EditText name = createInput("Chapter name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setText(chapter.name);
        Spinner status = createSpinner(java.util.Arrays.asList(
                "NOT_STARTED", "IN_PROGRESS", "COMPLETED"));
        int statusIndex = java.util.Arrays.asList(
                "NOT_STARTED", "IN_PROGRESS", "COMPLETED").indexOf(chapter.syllabusStatus);
        status.setSelection(Math.max(0, statusIndex));
        LinearLayout form = createForm();
        form.addView(name);
        form.addView(status);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit chapter")
                .setView(form)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String updatedName = name.getText().toString().trim();
                    if (updatedName.isEmpty()) {
                        name.setError("Chapter name is required");
                        return;
                    }
                    chapter.name = updatedName;
                    chapter.syllabusStatus = status.getSelectedItem().toString();
                    academicRepository.updateChapter(chapter);
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void showEditTopicDialog(Topic topic) {
        EditText name = createInput("Topic name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setText(topic.name);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit topic")
                .setView(name)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String value = name.getText().toString().trim();
                    if (value.isEmpty()) {
                        name.setError("Topic name is required");
                        return;
                    }
                    topic.name = value;
                    academicRepository.updateTopic(topic);
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void showEditConceptDialog(Concept concept) {
        EditText name = createInput("Concept name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setText(concept.name);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit concept")
                .setView(name)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String value = name.getText().toString().trim();
                    if (value.isEmpty()) {
                        name.setError("Concept name is required");
                        return;
                    }
                    concept.name = value;
                    academicRepository.updateConcept(concept);
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void showMessage(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showAddTestDialog() {
        List<Subject> subjects = academicRepository.getSubjects();
        if (subjects.isEmpty()) {
            showMessage("Add a subject first", "Tests must be linked to a subject.");
            return;
        }
        EditText title = createInput("Test name", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText examType = createInput("Examination type (optional)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText maximum = createInput("Maximum marks",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText marks = createInput("Marks obtained (optional)",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText accuracy = createInput("Accuracy percent (optional)",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText duration = createInput("Time taken in minutes (optional)",
                InputType.TYPE_CLASS_NUMBER);
        EditText mistakeCategories = createInput("Mistake categories, comma-separated",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        Spinner subjectSpinner = createSpinner(subjectLabels(subjects));
        List<Chapter> chapters = academicRepository.getChapters();
        List<String> chapterOptions = new java.util.ArrayList<>();
        chapterOptions.add("No chapter selected");
        chapterOptions.addAll(chapterLabels(chapters));
        Spinner chapterSpinner = createSpinner(chapterOptions);
        Spinner conceptSpinner = createSpinner(
                java.util.Collections.singletonList("No concept selected"));
        chapterSpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(android.widget.AdapterView<?> parent,
                                               View view, int position, long id) {
                        List<String> concepts = new java.util.ArrayList<>();
                        concepts.add("No concept selected");
                        if (position > 0) {
                            for (Concept concept : academicRepository.getConcepts(
                                    chapters.get(position - 1).id)) {
                                concepts.add(concept.name);
                            }
                        }
                        conceptSpinner.setAdapter(new ArrayAdapter<>(MainActivity.this,
                                android.R.layout.simple_spinner_item, concepts));
                    }

                    @Override
                    public void onNothingSelected(android.widget.AdapterView<?> parent) {
                    }
                });
        Spinner examination = createSpinner(java.util.Arrays.asList(
                "Practice test", "School test", "Board examination", "Other"));
        Long[] testDate = {System.currentTimeMillis()};
        Button dateButton = new Button(this);
        dateButton.setAllCaps(false);
        dateButton.setText(DateFormat.getDateInstance(DateFormat.MEDIUM)
                .format(new Date(testDate[0])));
        dateButton.setTextColor(getColor(R.color.apex_ice));
        dateButton.setOnClickListener(view -> {
            Calendar date = Calendar.getInstance();
            new DatePickerDialog(this, (picker, year, month, day) -> {
                Calendar selected = Calendar.getInstance();
                selected.set(year, month, day, 12, 0, 0);
                selected.set(Calendar.MILLISECOND, 0);
                testDate[0] = selected.getTimeInMillis();
                dateButton.setText(DateFormat.getDateInstance(DateFormat.MEDIUM)
                        .format(selected.getTime()));
            }, date.get(Calendar.YEAR), date.get(Calendar.MONTH),
                    date.get(Calendar.DAY_OF_MONTH)).show();
        });
        CheckBox verified = new CheckBox(this);
        verified.setText("Answers were independently evaluated against a marking key");
        verified.setTextColor(getColor(R.color.apex_text));
        LinearLayout form = createForm();
        form.addView(title);
        form.addView(examination);
        form.addView(dateButton);
        form.addView(examType);
        form.addView(subjectSpinner);
        form.addView(chapterSpinner);
        form.addView(conceptSpinner);
        form.addView(maximum);
        form.addView(marks);
        form.addView(accuracy);
        form.addView(duration);
        form.addView(mistakeCategories);
        form.addView(verified);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Record test result")
                .setView(form)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE RESULT", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String testName = title.getText().toString().trim();
                    if (testName.isEmpty()) {
                        title.setError("Test name is required");
                        return;
                    }
                    double maxMarks;
                    try {
                        maxMarks = Double.parseDouble(maximum.getText().toString().trim());
                        if (maxMarks <= 0) throw new NumberFormatException();
                    } catch (NumberFormatException exception) {
                        maximum.setError("Enter a maximum score greater than zero");
                        return;
                    }
                    Double marksValue = parseOptionalDouble(marks);
                    if (!marks.getText().toString().trim().isEmpty()
                            && (marksValue == null || marksValue < 0 || marksValue > maxMarks)) {
                        marks.setError("Marks must be between zero and the maximum");
                        return;
                    }
                    Double accuracyValue = parseOptionalDouble(accuracy);
                    if (!accuracy.getText().toString().trim().isEmpty()
                            && (accuracyValue == null || accuracyValue < 0 || accuracyValue > 100)) {
                        accuracy.setError("Accuracy must be between 0 and 100");
                        return;
                    }
                    Long durationMillis = null;
                    if (!duration.getText().toString().trim().isEmpty()) {
                        try {
                            long minutes = Long.parseLong(duration.getText().toString().trim());
                            if (minutes <= 0) throw new NumberFormatException();
                            durationMillis = minutes * 60_000;
                        } catch (NumberFormatException exception) {
                            duration.setError("Enter a positive number of minutes");
                            return;
                        }
                    }
                    Subject subject = subjects.get(subjectSpinner.getSelectedItemPosition());
                    List<Long> chapterIds = new java.util.ArrayList<>();
                    Long conceptId = null;
                    int chapterPosition = chapterSpinner.getSelectedItemPosition();
                    if (chapterPosition > 0) {
                        Chapter selected = chapters.get(chapterPosition - 1);
                        if (selected.subjectId != subject.id) {
                            chapterSpinner.setSelection(0);
                            showMessage("Chapter subject mismatch",
                                    "Select a chapter belonging to the chosen subject.");
                            return;
                        }
                        chapterIds.add(selected.id);
                        int conceptPosition = conceptSpinner.getSelectedItemPosition();
                        if (conceptPosition > 0) {
                            List<Concept> concepts =
                                    academicRepository.getConcepts(selected.id);
                            conceptId = concepts.get(conceptPosition - 1).id;
                        }
                    }
                    try {
                        academicRepository.recordTest(
                                testName,
                                examType.getText().toString().trim().isEmpty()
                                        ? examination.getSelectedItem().toString()
                                        : examType.getText().toString().trim(),
                                subject.id, chapterIds, maxMarks, marksValue,
                                accuracyValue, durationMillis, conceptId,
                                verified.isChecked(),
                                testDate[0],
                                mistakeCategories.getText().toString());
                        dialog.dismiss();
                        render();
                    } catch (IllegalArgumentException exception) {
                        showMessage("Could not save test", exception.getMessage());
                    }
                }));
        dialog.show();
    }

    private Double parseOptionalDouble(EditText input) {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return null;
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private void showStudyEvidenceDialog() {
        List<Chapter> chapters = academicRepository.getChapters();
        if (chapters.isEmpty()) {
            showMessage("Add a chapter first",
                    "Study evidence is linked to a chapter in your syllabus.");
            return;
        }
        Spinner chapterSpinner = createSpinner(chapterLabels(chapters));
        Spinner conceptSpinner = createSpinner(
                java.util.Collections.singletonList("No concept selected"));
        chapterSpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(android.widget.AdapterView<?> parent,
                                               View view, int position, long id) {
                        List<String> concepts = new java.util.ArrayList<>();
                        concepts.add("No concept selected");
                        if (position >= 0 && position < chapters.size()) {
                            for (Concept concept : academicRepository.getConcepts(
                                    chapters.get(position).id)) {
                                concepts.add(concept.name);
                            }
                        }
                        conceptSpinner.setAdapter(new ArrayAdapter<>(MainActivity.this,
                                android.R.layout.simple_spinner_item, concepts));
                    }

                    @Override
                    public void onNothingSelected(android.widget.AdapterView<?> parent) {
                    }
                });
        List<StudySession> sessions = focusRepository.getRecentSessions();
        List<StudySession> completedSessions = new java.util.ArrayList<>();
        List<String> sessionOptions = new java.util.ArrayList<>();
        sessionOptions.add("No session linked");
        for (StudySession session : sessions) {
            if (session.completed && session.chapterId != null) {
                completedSessions.add(session);
                String activity = session.activityDescription == null
                        ? session.profile : session.activityDescription;
                sessionOptions.add(activity + " · "
                        + DateFormat.getDateInstance(DateFormat.MEDIUM)
                                .format(new Date(session.endedAtMillis)));
            }
        }
        Spinner sessionSpinner = createSpinner(sessionOptions);
        EditText summary = createInput("Study activity (for example: worked through exercises)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        CheckBox recall = new CheckBox(this);
        recall.setText("I completed a recall check");
        recall.setTextColor(getColor(R.color.apex_text));
        LinearLayout form = createForm();
        form.addView(chapterSpinner);
        form.addView(conceptSpinner);
        form.addView(sessionSpinner);
        form.addView(summary);
        form.addView(recall);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Record study evidence")
                .setView(form)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE EVIDENCE", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String value = summary.getText().toString().trim();
                    if (value.isEmpty()) {
                        summary.setError("Describe the study activity");
                        return;
                    }
                    Chapter chapter = chapters.get(chapterSpinner.getSelectedItemPosition());
                    String sessionId = null;
                    Long conceptId = null;
                    int conceptPosition = conceptSpinner.getSelectedItemPosition();
                    if (conceptPosition > 0) {
                        List<Concept> concepts = academicRepository.getConcepts(chapter.id);
                        conceptId = concepts.get(conceptPosition - 1).id;
                    }
                    int sessionPosition = sessionSpinner.getSelectedItemPosition();
                    if (sessionPosition > 0) {
                        StudySession session = completedSessions.get(sessionPosition - 1);
                        if (session.chapterId != chapter.id) {
                            showMessage("Session chapter mismatch",
                                    "Select the chapter linked to this study session.");
                            return;
                        }
                        sessionId = session.id;
                    }
                    academicRepository.addStudyEvidence(
                            chapter.subjectId, chapter.id, conceptId, sessionId, value,
                            recall.isChecked());
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void showReclassifyEvidenceDialog(AcademicEvidence evidence) {
        Spinner confidence = createSpinner(java.util.Arrays.asList(
                "LOW", "MODERATE", "HIGH"));
        String[] values = {"LOW", "MODERATE", "HIGH"};
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(evidence.confidence)) confidence.setSelection(i);
        }
        CheckBox independentlyVerified = new CheckBox(this);
        independentlyVerified.setText("This work was independently evaluated");
        independentlyVerified.setTextColor(getColor(R.color.apex_text));
        independentlyVerified.setChecked(
                "INDEPENDENTLY_VERIFIED".equals(evidence.verificationStatus));
        LinearLayout form = createForm();
        form.addView(confidence);
        form.addView(independentlyVerified);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Correct evidence classification")
                .setMessage("High confidence is reserved for independently evaluated work.")
                .setView(form)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String level = confidence.getSelectedItem().toString();
                    boolean verified = independentlyVerified.isChecked();
                    if ("HIGH".equals(level) && !verified) {
                        showMessage("Verification required",
                                "Select independent evaluation before assigning high confidence.");
                        return;
                    }
                    academicRepository.reclassifyEvidence(evidence, level,
                            verified ? "INDEPENDENTLY_VERIFIED" : "UNVERIFIED");
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void showAddTaskDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(8), dp(24), 0);

        EditText titleInput = new EditText(this);
        titleInput.setSingleLine(true);
        titleInput.setHint("Task title");
        titleInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        form.addView(titleInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        List<Subject> subjects = academicRepository.getSubjects();
        List<String> subjectOptions = new java.util.ArrayList<>();
        subjectOptions.add("No subject selected");
        subjectOptions.addAll(subjectLabels(subjects));
        Spinner subjectSpinner = createSpinner(subjectOptions);
        List<Chapter> chapters = academicRepository.getChapters();
        List<String> chapterOptions = new java.util.ArrayList<>();
        chapterOptions.add("No chapter selected");
        chapterOptions.addAll(chapterLabels(chapters));
        Spinner chapterSpinner = createSpinner(chapterOptions);
        Spinner priority = createSpinner(java.util.Arrays.asList("LOW", "NORMAL", "HIGH"));
        Spinner taskType = createSpinner(java.util.Arrays.asList(
                "STUDY", "DAILY", "WEEKLY", "REVISION", "BACKLOG"));
        EditText estimate = createInput("Estimated minutes (optional)",
                InputType.TYPE_CLASS_NUMBER);
        form.addView(subjectSpinner);
        form.addView(chapterSpinner);
        form.addView(priority);
        form.addView(taskType);
        form.addView(estimate);

        Long[] dueAtMillis = {null};
        Button dueButton = new Button(this);
        dueButton.setAllCaps(false);
        dueButton.setText("ADD DUE DATE");
        dueButton.setTextColor(getColor(R.color.apex_ice));
        dueButton.setOnClickListener(view -> {
            Calendar calendar = Calendar.getInstance();
            new DatePickerDialog(this, (picker, year, month, day) -> {
                Calendar dueDate = Calendar.getInstance();
                dueDate.set(year, month, day, 23, 59, 0);
                dueDate.set(Calendar.MILLISECOND, 0);
                dueAtMillis[0] = dueDate.getTimeInMillis();
                dueButton.setText(DateFormat.getDateInstance(DateFormat.MEDIUM)
                        .format(dueDate.getTime()));
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)).show();
        });
        form.addView(dueButton);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Add a task")
                .setView(form)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE TASK", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String title = titleInput.getText().toString().trim();
                    if (title.isEmpty()) {
                        titleInput.setError("Enter a task title");
                        return;
                    }
                    StudyTask task = new StudyTask();
                    task.setTitle(title);
                    task.setDueAtMillis(dueAtMillis[0]);
                    task.setCompleted(false);
                    int subjectIndex = subjectSpinner.getSelectedItemPosition();
                    if (subjectIndex > 0) {
                        Subject subject = subjects.get(subjectIndex - 1);
                        task.setSubjectId(subject.id);
                        int chapterIndex = chapterSpinner.getSelectedItemPosition();
                        if (chapterIndex > 0) {
                            Chapter chapter = chapters.get(chapterIndex - 1);
                            if (chapter.subjectId != subject.id) {
                                chapterSpinner.setSelection(0);
                                showMessage("Chapter subject mismatch",
                                        "Choose a chapter belonging to the selected subject.");
                                return;
                            }
                            task.setChapterId(chapter.id);
                        }
                    }
                    task.setPriority(priority.getSelectedItem().toString());
                    task.setTaskType(taskType.getSelectedItem().toString());
                    if (!estimate.getText().toString().trim().isEmpty()) {
                        try {
                            long minutes = Long.parseLong(estimate.getText().toString().trim());
                            if (minutes <= 0 || minutes > 1440) {
                                throw new NumberFormatException();
                            }
                            task.setEstimatedDurationMillis(minutes * 60_000);
                        } catch (NumberFormatException exception) {
                            estimate.setError("Enter 1 to 1440 minutes");
                            return;
                        }
                    }
                    taskRepository.addTask(task);
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void showTargetDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setSingleLine(true);
        input.setText(Integer.toString(getDailyTarget()));
        input.setHint("Minutes per day");
        input.setSelection(input.getText().length());
        int padding = dp(24);
        LinearLayout inputContainer = new LinearLayout(this);
        inputContainer.setPadding(padding, dp(8), padding, 0);
        inputContainer.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Daily study target")
                .setMessage("Set a target between 15 minutes and 12 hours.")
                .setView(inputContainer)
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String value = input.getText().toString().trim();
                    int minutes;
                    try {
                        minutes = Integer.parseInt(value);
                    } catch (NumberFormatException exception) {
                        input.setError("Enter a valid number of minutes");
                        return;
                    }
                    if (minutes < 15 || minutes > 720) {
                        input.setError("Choose between 15 and 720 minutes");
                        return;
                    }
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                            .putInt(PREF_DAILY_TARGET, minutes)
                            .apply();
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private int getDailyTarget() {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getInt(PREF_DAILY_TARGET, DEFAULT_TARGET_MINUTES);
    }

    private void addEyebrow(String text) {
        TextView view = createText(text, 11, R.color.apex_ice, true);
        view.setLetterSpacing(0.12f);
        addPageView(view, 0, 0, dp(8));
    }

    private void addHeading(String text) {
        TextView view = createText(text, 25, R.color.apex_text, true);
        addPageView(view, 0, 0, dp(6));
    }

    private void addBody(String text) {
        TextView view = createText(text, 14, R.color.apex_muted, false);
        addPageView(view, 0, 0, dp(18));
    }

    private LinearLayout createPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundResource(R.drawable.panel_background);
        panel.setPadding(dp(16), dp(15), dp(16), dp(15));
        return panel;
    }

    private void addPanelHeading(LinearLayout panel, String text) {
        TextView heading = createText(text, 11, R.color.apex_ice, true);
        heading.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        panel.addView(heading, params);
    }

    private TextView addPanelText(LinearLayout panel, String text, int size,
                                  boolean bold, int colorResource) {
        TextView view = createText(text, size, colorResource, bold);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(8);
        panel.addView(view, params);
        return view;
    }

    private TextView createText(String text, int size, int colorResource, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(getColor(colorResource));
        if (bold) {
            view.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        }
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private void addActionButton(LinearLayout panel, String label, Runnable action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(getColor(R.color.apex_text));
        button.setTextSize(12);
        button.setBackgroundResource(R.drawable.primary_button_background);
        button.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        params.topMargin = dp(8);
        panel.addView(button, params);
    }

    private void addPanelToPage(LinearLayout panel) {
        addPageView(panel, 0, 0, dp(12));
    }

    private void addPageView(View view, int left, int top, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(left, top, 0, bottom);
        pageContent.addView(view, params);
    }

    private void addDivider(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(getColor(R.color.apex_border));
        parent.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
    }

    private String formatDuration(int minutes) {
        int hours = minutes / 60;
        int remainingMinutes = minutes % 60;
        if (hours == 0) {
            return remainingMinutes + " min / day";
        }
        if (remainingMinutes == 0) {
            return hours + " hr / day";
        }
        return hours + " hr " + remainingMinutes + " min / day";
    }

    private boolean isSameDay(Long timestamp, int year, int dayOfYear) {
        if (timestamp == null) {
            return false;
        }
        Calendar date = Calendar.getInstance();
        date.setTimeInMillis(timestamp);
        return date.get(Calendar.YEAR) == year
                && date.get(Calendar.DAY_OF_YEAR) == dayOfYear;
    }

    private long startOfDay(Calendar date) {
        Calendar start = (Calendar) date.clone();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        return start.getTimeInMillis();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
