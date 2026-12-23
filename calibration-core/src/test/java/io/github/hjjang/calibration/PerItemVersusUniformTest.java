package io.github.hjjang.calibration;

import io.github.hjjang.calibration.measure.DatasetSplit;
import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.policy.CalibrationPolicy;
import io.github.hjjang.calibration.policy.CalibrationSettings;
import io.github.hjjang.calibration.policy.PolicyCalibrator;
import io.github.hjjang.calibration.report.PolicyEvaluation;
import io.github.hjjang.calibration.report.PolicyEvaluator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 이 저장소의 핵심 주장에 대한 검증.
 *
 * <p>항목마다 난이도 편차가 크면 임계값 하나로는 정확도와 처리량을 동시에 만족시킬 수 없다.
 * 같은 안전선에서 항목별 기준이 검수량을 더 줄이는지를 검증셋에서 확인한다.
 *
 * @author hjjang
 */
class PerItemVersusUniformTest {

    private final PolicyCalibrator calibrator = new PolicyCalibrator();
    private final PolicyEvaluator evaluator = new PolicyEvaluator();
    private final CalibrationSettings settings = CalibrationSettings.defaults();

    /** 난이도가 제각각인 항목 묶음. 실제로 보정이 필요한 상황을 만든다. */
    private List<JudgmentRecord> mixedDifficulty() {
        List<JudgmentRecord> records = new ArrayList<>();
        records.addAll(JudgmentFixtures.item("ITEM-A", "v1", 1_200, 0.03, 0.55, 0.80, 101L));
        records.addAll(JudgmentFixtures.item("ITEM-B", "v1", 1_200, 0.06, 0.60, 0.75, 102L));
        records.addAll(JudgmentFixtures.item("ITEM-C", "v1", 1_200, 0.18, 0.85, 0.60, 103L));
        records.addAll(JudgmentFixtures.item("ITEM-D", "v1", 1_200, 0.32, 0.95, 0.40, 104L));
        return records;
    }

    @Test
    @DisplayName("같은 안전선에서 항목별 기준이 검수량을 더 줄인다")
    void perItemThresholdsCutMoreReviewLoad() {
        DatasetSplit split = DatasetSplit.holdout(mixedDifficulty(), 0.7, 2026L);

        CalibrationPolicy uniform = calibrator.calibrateUniform(split.calibrationSet(), settings);
        CalibrationPolicy perItem = calibrator.calibratePerItem(split.calibrationSet(), settings);

        PolicyEvaluation uniformResult = evaluator.evaluate(uniform, split.holdoutSet());
        PolicyEvaluation perItemResult = evaluator.evaluate(perItem, split.holdoutSet());

        assertThat(perItemResult.routedToReview()).isLessThan(uniformResult.routedToReview());
        assertThat(perItemResult.automationRate()).isGreaterThan(uniformResult.automationRate());
    }

    @Test
    @DisplayName("기준을 세운 적 없는 검증셋에서도 오판 통과율이 목표 근처에 머문다")
    void targetHoldsOnUnseenRecords() {
        DatasetSplit split = DatasetSplit.holdout(mixedDifficulty(), 0.7, 2026L);
        CalibrationPolicy perItem = calibrator.calibratePerItem(split.calibrationSet(), settings);

        PolicyEvaluation result = evaluator.evaluate(perItem, split.holdoutSet());

        assertThat(result.autoConfirmed()).isPositive();
        // 보정셋에서 잡은 상한이 검증셋에서 크게 무너지지 않는지 본다.
        assertThat(result.escapeRate()).isLessThan(settings.targetEscapeRate() * 3);
    }

    @Test
    @DisplayName("어려운 항목은 자동 확정에서 빠지고 쉬운 항목이 자동화를 끌어올린다")
    void easyItemsCarryTheAutomation() {
        CalibrationPolicy perItem = calibrator.calibratePerItem(mixedDifficulty(), settings);

        double easyCoverage = perItem.policyFor("ITEM-A").coverage();
        double hardCoverage = perItem.policyFor("ITEM-D").coverage();

        assertThat(easyCoverage).isGreaterThan(0.8);
        assertThat(hardCoverage).isLessThan(easyCoverage);
    }

    @Test
    @DisplayName("안전선을 좁히면 자동화가 줄고 오판 통과도 함께 줄어든다")
    void tighterTargetTradesAutomationForSafety() {
        DatasetSplit split = DatasetSplit.holdout(mixedDifficulty(), 0.7, 2026L);

        PolicyEvaluation loose = evaluator.evaluate(
                calibrator.calibratePerItem(split.calibrationSet(), settings.withTargetEscapeRate(0.05)),
                split.holdoutSet());
        PolicyEvaluation strict = evaluator.evaluate(
                calibrator.calibratePerItem(split.calibrationSet(), settings.withTargetEscapeRate(0.002)),
                split.holdoutSet());

        assertThat(strict.automationRate()).isLessThan(loose.automationRate());
        assertThat(strict.escapedErrors()).isLessThanOrEqualTo(loose.escapedErrors());
    }
}
