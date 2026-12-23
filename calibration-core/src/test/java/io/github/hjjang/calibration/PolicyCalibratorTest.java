package io.github.hjjang.calibration;

import io.github.hjjang.calibration.model.Destination;
import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.model.Verdict;
import io.github.hjjang.calibration.policy.CalibrationPolicy;
import io.github.hjjang.calibration.policy.CalibrationSettings;
import io.github.hjjang.calibration.policy.ItemPolicy;
import io.github.hjjang.calibration.policy.PolicyCalibrator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 임계값 산출이 목표 안전선을 지키는지, 그리고 지킬 수 없을 때 물러서는지.
 *
 * @author hjjang
 */
class PolicyCalibratorTest {

    private final PolicyCalibrator calibrator = new PolicyCalibrator();
    private final CalibrationSettings settings = CalibrationSettings.defaults();

    @Test
    @DisplayName("표본이 최소치에 못 미치는 항목은 자동 확정하지 않는다")
    void thinEvidenceFallsBackToFullReview() {
        List<JudgmentRecord> records =
                JudgmentFixtures.item("ITEM-A", "v1", 10, 0.0, 0.5, 0.9, 1L);

        CalibrationPolicy policy = calibrator.calibratePerItem(records, settings);
        ItemPolicy item = policy.policyFor("ITEM-A");

        assertThat(item.alwaysReview()).isTrue();
        assertThat(item.basis()).contains("최소 30건");
    }

    @Test
    @DisplayName("확신도가 정확도와 잘 갈리는 항목은 대부분을 자동 확정할 수 있다")
    void separableItemGetsThreshold() {
        List<JudgmentRecord> records =
                JudgmentFixtures.item("ITEM-EASY", "v1", 600, 0.05, 0.60, 0.80, 7L);

        ItemPolicy item = calibrator.calibratePerItem(records, settings).policyFor("ITEM-EASY");

        assertThat(item.alwaysReview()).isFalse();
        assertThat(item.coverage()).isGreaterThan(0.9);
        assertThat(item.withinAutoZone().upperBound(settings.z()))
                .isLessThanOrEqualTo(settings.targetEscapeRate());
    }

    @Test
    @DisplayName("상한을 지키는 선에서는 틀린 건이 섞이더라도 범위를 더 넓힌다")
    void thresholdWidensWhileTheBoundHolds() {
        List<JudgmentRecord> records =
                JudgmentFixtures.item("ITEM-EASY", "v1", 600, 0.05, 0.60, 0.80, 7L);

        ItemPolicy item = calibrator.calibratePerItem(records, settings).policyFor("ITEM-EASY");

        // 틀린 판정의 확신도 상한(0.60)보다 낮은 지점까지 내려가 범위를 넓혔고,
        // 그 결과 자동 확정 구간에 틀린 건이 섞였는데도 상한은 여전히 목표 안에 있다.
        assertThat(item.confidenceThreshold()).isLessThan(0.60);
        assertThat(item.withinAutoZone().disagreements()).isGreaterThan(0L);
        assertThat(item.withinAutoZone().upperBound(settings.z()))
                .isLessThanOrEqualTo(settings.targetEscapeRate());
    }

    @Test
    @DisplayName("산출된 임계값 구간의 불일치 상한은 목표를 넘지 않는다")
    void chosenThresholdHonoursTheTarget() {
        List<JudgmentRecord> records =
                JudgmentFixtures.item("ITEM-EASY", "v1", 800, 0.08, 0.65, 0.75, 11L);

        ItemPolicy item = calibrator.calibratePerItem(records, settings).policyFor("ITEM-EASY");

        assertThat(item.alwaysReview()).isFalse();
        assertThat(item.withinAutoZone().upperBound(settings.z()))
                .isLessThanOrEqualTo(settings.targetEscapeRate());
    }

    @Test
    @DisplayName("확신도가 정확도를 가르지 못하는 항목은 전건 검수로 남는다")
    void inseparableItemStaysUnderReview() {
        List<JudgmentRecord> records =
                JudgmentFixtures.item("ITEM-HARD", "v1", 600, 0.30, 1.00, 0.30, 13L);

        ItemPolicy item = calibrator.calibratePerItem(records, settings).policyFor("ITEM-HARD");

        assertThat(item.alwaysReview()).isTrue();
        assertThat(item.basis()).contains("어떤 임계값에서도");
    }

    @Test
    @DisplayName("항목마다 난이도가 다르면 임계값도 다르게 잡힌다")
    void thresholdsDifferPerItem() {
        List<JudgmentRecord> records = new ArrayList<>();
        records.addAll(JudgmentFixtures.item("ITEM-EASY", "v1", 600, 0.03, 0.55, 0.75, 21L));
        records.addAll(JudgmentFixtures.item("ITEM-MID", "v1", 600, 0.15, 0.80, 0.70, 22L));

        CalibrationPolicy policy = calibrator.calibratePerItem(records, settings);

        ItemPolicy easy = policy.policyFor("ITEM-EASY");
        ItemPolicy mid = policy.policyFor("ITEM-MID");
        assertThat(easy.alwaysReview()).isFalse();
        assertThat(easy.confidenceThreshold()).isLessThan(
                mid.alwaysReview() ? 1.0 : mid.confidenceThreshold());
    }

    @Test
    @DisplayName("결론을 내지 못한 판정은 확신도와 무관하게 사람에게 간다")
    void inconclusiveNeverAutoConfirms() {
        List<JudgmentRecord> records =
                new ArrayList<>(JudgmentFixtures.item("ITEM-EASY", "v1", 600, 0.03, 0.55, 0.75, 31L));
        records.add(JudgmentFixtures.inconclusive("ITEM-EASY", "x-1", "v1"));

        CalibrationPolicy policy = calibrator.calibratePerItem(records, settings);

        assertThat(policy.route("ITEM-EASY", Verdict.INCONCLUSIVE, 0.99).destination())
                .isEqualTo(Destination.REVIEWER);
    }

    @Test
    @DisplayName("보정된 적 없는 항목은 통과시키지 않고 사람에게 보낸다")
    void unknownItemDefaultsToReview() {
        List<JudgmentRecord> records =
                JudgmentFixtures.item("ITEM-EASY", "v1", 600, 0.03, 0.55, 0.75, 41L);

        CalibrationPolicy policy = calibrator.calibratePerItem(records, settings);

        assertThat(policy.policyFor("ITEM-NEW")).isNull();
        assertThat(policy.route("ITEM-NEW", Verdict.PASS, 1.0).destination())
                .isEqualTo(Destination.REVIEWER);
    }

    @Test
    @DisplayName("안전선을 좁히면 자동 확정 범위도 함께 좁아진다")
    void tighterTargetShrinksCoverage() {
        List<JudgmentRecord> records =
                JudgmentFixtures.item("ITEM-EASY", "v1", 1_200, 0.10, 0.70, 0.60, 51L);

        ItemPolicy loose = calibrator
                .calibratePerItem(records, settings.withTargetEscapeRate(0.05))
                .policyFor("ITEM-EASY");
        ItemPolicy strict = calibrator
                .calibratePerItem(records, settings.withTargetEscapeRate(0.005))
                .policyFor("ITEM-EASY");

        double looseCoverage = loose.alwaysReview() ? 0.0 : loose.coverage();
        double strictCoverage = strict.alwaysReview() ? 0.0 : strict.coverage();
        assertThat(strictCoverage).isLessThan(looseCoverage);
    }
}
