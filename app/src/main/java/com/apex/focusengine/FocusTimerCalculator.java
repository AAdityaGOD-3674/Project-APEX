package com.apex.focusengine;

public final class FocusTimerCalculator {
    private FocusTimerCalculator() {
    }

    public static long elapsedActiveMillis(long accumulatedMillis, Long runningSinceMillis,
                                           Long pausedAtMillis, long nowMillis) {
        long elapsed = Math.max(0, accumulatedMillis);
        if (runningSinceMillis != null && pausedAtMillis == null) {
            elapsed += Math.max(0, nowMillis - runningSinceMillis);
        }
        return elapsed;
    }

    public static long remainingMillis(long plannedDurationMillis,
                                       long elapsedActiveMillis) {
        return Math.max(0, plannedDurationMillis - elapsedActiveMillis);
    }
}
