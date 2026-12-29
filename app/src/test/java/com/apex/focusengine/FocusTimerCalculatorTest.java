package com.apex.focusengine;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FocusTimerCalculatorTest {
    @Test
    public void runningTimerUsesWallClockElapsedTime() {
        long elapsed = FocusTimerCalculator.elapsedActiveMillis(
                10_000L, 20_000L, null, 25_000L);
        assertEquals(15_000L, elapsed);
    }

    @Test
    public void pausedTimerExcludesPausedWallClockTime() {
        long elapsed = FocusTimerCalculator.elapsedActiveMillis(
                10_000L, 20_000L, 30_000L, 90_000L);
        assertEquals(10_000L, elapsed);
    }

    @Test
    public void resumeAndEndOnlyChangeRemainingTime() {
        long remaining = FocusTimerCalculator.remainingMillis(
                60_000L, 45_000L);
        assertEquals(15_000L, remaining);
    }

    @Test
    public void remainingTimeNeverBecomesNegative() {
        long remaining = FocusTimerCalculator.remainingMillis(
                60_000L, 80_000L);
        assertEquals(0L, remaining);
    }
}
