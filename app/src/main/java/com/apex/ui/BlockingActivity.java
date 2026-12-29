package com.apex.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.apex.R;
import com.apex.data.entities.StudySession;
import com.apex.data.repositories.FocusRepository;
import com.apex.focusengine.FocusTimerCalculator;

public final class BlockingActivity extends Activity {
    public static final String EXTRA_PACKAGE = "blocked_package";
    private static final String PREFS_NAME = "apex_preferences";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(32), dp(32), dp(32), dp(32));
        root.setBackgroundColor(getColor(R.color.apex_background));

        TextView heading = new TextView(this);
        heading.setText("DISTRACTION INTERRUPTED");
        heading.setTextColor(getColor(R.color.apex_orange));
        heading.setTextSize(20);
        heading.setTypeface(android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);

        TextView message = new TextView(this);
        message.setText("Your selected restriction detected an app outside "
                + "the approved list. Emergency calling and essential device "
                + "functions remain available.");
        message.setTextColor(getColor(R.color.apex_text));
        message.setTextSize(15);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, dp(20), 0, dp(28));

        Button returnButton = new Button(this);
        returnButton.setAllCaps(false);
        returnButton.setText("RETURN TO APEX");
        returnButton.setTextColor(getColor(R.color.apex_text));
        returnButton.setBackgroundResource(R.drawable.primary_button_background);
        returnButton.setOnClickListener(view -> {
            IntentLauncher.openMain(this);
            finish();
        });

        Button overrideButton = new Button(this);
        overrideButton.setAllCaps(false);
        overrideButton.setText("PAUSE AND MANUAL OVERRIDE");
        overrideButton.setTextColor(getColor(R.color.apex_ice));
        overrideButton.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        overrideButton.setOnClickListener(view -> {
            pauseSession();
            IntentLauncher.openMain(this);
            finish();
        });

        root.addView(heading);
        root.addView(message);
        root.addView(returnButton, dpLayout(dp(260), dp(48)));
        root.addView(overrideButton, dpLayout(dp(260), dp(48)));
        setContentView(root);
    }

    private void pauseSession() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        long now = System.currentTimeMillis();
        long accumulated = prefs.getLong("focus_accumulated", 0);
        long runningSince = prefs.getLong("focus_running_since", now);
        long elapsed = FocusTimerCalculator.elapsedActiveMillis(
                accumulated, runningSince, null, now);
        prefs.edit()
                .putString("focus_state", "PAUSED")
                .putLong("focus_accumulated", elapsed)
                .putLong("focus_paused_at", now)
                .remove("focus_running_since")
                .apply();

        String sessionId = prefs.getString("focus_session_id", null);
        if (sessionId != null) {
            FocusRepository repository = new FocusRepository(this);
            StudySession session = repository.getById(sessionId);
            if (session != null) {
                session.activeElapsedMillis = elapsed;
                session.state = "PAUSED";
                repository.updateSession(session);
            }
        }
    }

    private LinearLayout.LayoutParams dpLayout(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class IntentLauncher {
        static void openMain(Activity activity) {
            android.content.Intent intent =
                    new android.content.Intent(activity, MainActivity.class);
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(intent);
        }
    }
}
