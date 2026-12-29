package com.apex.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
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

import com.apex.R;
import com.apex.data.entities.StudyTask;
import com.apex.data.repositories.TaskRepository;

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

    private static final String[] SECTIONS = {
            "HOME", "PLAN", "FOCUS", "AI", "STATS"
    };

    private LinearLayout pageContent;
    private LinearLayout bottomNavigation;
    private TaskRepository taskRepository;
    private int selectedSection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        pageContent = findViewById(R.id.page_content);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        taskRepository = new TaskRepository(this);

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
    protected void onDestroy() {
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
                renderStatusPage(
                        "FOCUS ENGINE",
                        "A focused study timer, session history and consent-based distraction controls are planned for v0.2.");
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
