package com.apex.veritas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.apex.data.entities.TestRecord;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class MasteryEngineTest {
    private final MasteryEngine engine = new MasteryEngine();

    @Test
    public void noEvidenceRemainsUnassessed() {
        assertEquals(MasteryEngine.UNASSESSED,
                engine.evaluate(false, Collections.emptyList()).status);
    }

    @Test
    public void studyEvidenceIntroducesConceptWithoutClaimingMastery() {
        assertEquals(MasteryEngine.INTRODUCED,
                engine.evaluate(true, Collections.emptyList()).status);
    }

    @Test
    public void oneAssessmentCannotEstablishConsistentMastery() {
        TestRecord test = test(95, true, 1_000);
        assertEquals(MasteryEngine.DEVELOPING,
                engine.evaluate(false, Collections.singletonList(test)).status);
    }

    @Test
    public void repeatedVerifiedScoresCanBecomeConsistent() {
        TestRecord first = test(75, true, 1_000);
        TestRecord second = test(82, true, 2_000);
        assertEquals(MasteryEngine.CONSISTENT,
                engine.evaluate(false, Arrays.asList(first, second)).status);
    }

    @Test
    public void masteredRequiresRepeatedHighScoresAcrossTime() {
        long week = 7L * 24 * 60 * 60 * 1000;
        TestRecord first = test(90, true, 1_000);
        TestRecord second = test(88, true, week / 2);
        TestRecord third = test(92, true, week + 1_000);
        assertEquals(MasteryEngine.MASTERED,
                engine.evaluate(false, Arrays.asList(first, second, third)).status);
    }

    @Test
    public void unverifiedScoresDoNotCountAsReliableMasteryEvidence() {
        TestRecord test = test(99, false, 1_000);
        MasteryEngine.Result result =
                engine.evaluate(false, Collections.singletonList(test));
        assertEquals(0, result.reliableAssessmentCount);
        assertEquals(MasteryEngine.DEVELOPING, result.status);
    }

    @Test
    public void insufficientEvidenceAndLowObservedPerformanceAreDistinguished() {
        MasteryEngine.Result insufficient = engine.evaluate(
                false, Collections.singletonList(test(90, true, 1_000)));
        MasteryEngine.Result concern = engine.evaluate(
                false, Collections.singletonList(test(40, false, 1_000)));
        assertEquals("INSUFFICIENT_REPEATED_VERIFIED_EVIDENCE",
                insufficient.evidenceBasis);
        assertEquals("LOW_OBSERVED_SCORE_REQUIRES_REVIEW", concern.evidenceBasis);
    }

    @Test
    public void missingScoreIsNotInvented() {
        TestRecord test = new TestRecord();
        test.scorePercent = null;
        assertNull(MasteryEngine.scorePercent(test));
    }

    private TestRecord test(double score, boolean verified, long date) {
        TestRecord test = new TestRecord();
        test.maximumMarks = 100;
        test.marksObtained = score;
        test.scorePercent = score;
        test.independentlyVerified = verified;
        test.takenAtMillis = date;
        return test;
    }
}
