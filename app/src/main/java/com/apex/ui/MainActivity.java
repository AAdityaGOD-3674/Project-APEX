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
import android.widget.TextView;
import android.provider.Settings;

import com.apex.R;
import com.apex.data.entities.StudyTask;
import com.apex.data.entities.StudySession;
import com.apex.data.repositories.FocusRepository;
import com.apex.data.repositories.TaskRepository;
import com.apex.focusengine.FocusTimerCalculator;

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
    private static final int DEFAULT_FOCUS_MINUTES = 25;

    private static final String[] SECTIONS = {
            "HOME", "PLAN", "FOCUS", "AI", "STATS"
    };

    private LinearLayout pageContent;
    private LinearLayout bottomNavigation;
    private TaskRepository taskRepository;
    private FocusRepository focusRepository;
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
                renderStatusPage(
                        "VERITAS / AI",
                        "Academic records stay on this device. Cloud AI, evidence verification and notebook intelligence are not connected in v0.1.");
                break;
            case 4:
                renderStatusPage(
                        "STATS",
                        "Study-time and performance analytics will appear after sessions and assessments can be recorded. No activity is inferred in v0.1.");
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
        addPanelText(targetPanel, "Actual focus time is not tracked yet; session logging is planned for v0.2.",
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
        addPanelText(intelligencePanel, "No assessments recorded yet.",
                13, false, R.color.apex_muted);
        addPanelText(intelligencePanel, "AI recommendations are unavailable until an AI service is connected.",
                13, false, R.color.apex_muted);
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

        LinearLayout notePanel = createPanel();
        addPanelHeading(notePanel, "PLANNER STATUS");
        addPanelText(notePanel,
                "Tasks and due dates are stored locally. Adaptive scheduling and approval of schedule changes are planned for a later milestone.",
                13, false, R.color.apex_muted);
        addPanelToPage(notePanel);
    }

    private void renderStatusPage(String title, String message) {
        addEyebrow("APEX MODULE");
        addHeading(title);

        LinearLayout panel = createPanel();
        addPanelHeading(panel, "CURRENT AVAILABILITY");
        addPanelText(panel, message, 14, false, R.color.apex_text);
        addPanelToPage(panel);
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
        StudySession session = focusRepository.startSession(
                minutes * 60 * 1000, profile);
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
        addPanelText(panel, task.getTitle() + "\n" + due, 14, false, R.color.apex_text);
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
        row.addView(taskDetails, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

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
                    taskRepository.addTask(title, dueAtMillis[0]);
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
