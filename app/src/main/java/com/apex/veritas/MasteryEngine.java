package com.apex.veritas;

import com.apex.data.entities.TestRecord;

import java.util.ArrayList;
import java.util.List;

public final class MasteryEngine {
    public static final String UNASSESSED = "UNASSESSED";
    public static final String INTRODUCED = "INTRODUCED";
    public static final String DEVELOPING = "DEVELOPING";
    public static final String CONSISTENT = "CONSISTENT";
    public static final String MASTERED = "MASTERED";

    private static final double CONSISTENT_THRESHOLD = 70.0;
    private static final double MASTERED_THRESHOLD = 85.0;
    private static final long MASTERED_SPAN_MILLIS = 7L * 24 * 60 * 60 * 1000;

    public Result evaluate(boolean hasStudyEvidence, List<TestRecord> tests) {
        List<TestRecord> verified = new ArrayList<>();
        for (TestRecord test : tests) {
            if (test.independentlyVerified && scorePercent(test) != null) {
                verified.add(test);
            }
        }
        if (verified.size() >= 3 && allAtLeast(verified, MASTERED_THRESHOLD)
                && spansAtLeast(verified, MASTERED_SPAN_MILLIS)) {
            return new Result(MASTERED, verified.size(), average(verified),
                    "REPEATED_VERIFIED_HIGH_PERFORMANCE");
        }
        if (verified.size() >= 2 && allAtLeast(verified, CONSISTENT_THRESHOLD)) {
            return new Result(CONSISTENT, verified.size(), average(verified),
                    "REPEATED_VERIFIED_ASSESSMENTS");
        }
        if (!verified.isEmpty() || !tests.isEmpty()) {
            boolean lowObservedPerformance = false;
            for (TestRecord test : tests) {
                Double score = scorePercent(test);
                if (score != null && score < CONSISTENT_THRESHOLD) {
                    lowObservedPerformance = true;
                    break;
                }
            }
            return new Result(DEVELOPING, verified.size(),
                    verified.isEmpty() ? null : average(verified),
                    lowObservedPerformance
                            ? "LOW_OBSERVED_SCORE_REQUIRES_REVIEW"
                            : "INSUFFICIENT_REPEATED_VERIFIED_EVIDENCE");
        }
        if (hasStudyEvidence) {
            return new Result(INTRODUCED, 0, null, "STUDY_EVIDENCE_ONLY");
        }
        return new Result(UNASSESSED, 0, null, "NO_EVIDENCE");
    }

    public static Double scorePercent(TestRecord test) {
        if (test.marksObtained != null && test.maximumMarks > 0) {
            return Math.max(0, Math.min(100, test.marksObtained / test.maximumMarks * 100));
        }
        if (test.accuracyPercent != null) {
            return Math.max(0, Math.min(100, test.accuracyPercent));
        }
        if (test.scorePercent != null && test.scorePercent >= 0) {
            return Math.max(0, Math.min(100, test.scorePercent));
        }
        return null;
    }

    private boolean allAtLeast(List<TestRecord> tests, double threshold) {
        for (TestRecord test : tests) {
            Double score = scorePercent(test);
            if (score == null || score < threshold) {
                return false;
            }
        }
        return true;
    }

    private boolean spansAtLeast(List<TestRecord> tests, long minimumSpan) {
        long earliest = Long.MAX_VALUE;
        long latest = Long.MIN_VALUE;
        for (TestRecord test : tests) {
            earliest = Math.min(earliest, test.takenAtMillis);
            latest = Math.max(latest, test.takenAtMillis);
        }
        return latest - earliest >= minimumSpan;
    }

    private double average(List<TestRecord> tests) {
        double total = 0;
        for (TestRecord test : tests) {
            Double score = scorePercent(test);
            if (score != null) {
                total += score;
            }
        }
        return total / tests.size();
    }

    public static final class Result {
        public final String status;
        public final int reliableAssessmentCount;
        public final Double averagePercent;
        public final String evidenceBasis;

        Result(String status, int reliableAssessmentCount, Double averagePercent,
               String evidenceBasis) {
            this.status = status;
            this.reliableAssessmentCount = reliableAssessmentCount;
            this.averagePercent = averagePercent;
            this.evidenceBasis = evidenceBasis;
        }
    }
}
