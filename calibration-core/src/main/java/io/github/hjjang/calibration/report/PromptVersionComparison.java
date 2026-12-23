package io.github.hjjang.calibration.report;

import io.github.hjjang.calibration.measure.DatasetSplit;
import io.github.hjjang.calibration.measure.DisagreementStats;
import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.policy.CalibrationPolicy;
import io.github.hjjang.calibration.policy.CalibrationSettings;
import io.github.hjjang.calibration.policy.ItemPolicy;
import io.github.hjjang.calibration.policy.PolicyCalibrator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 프롬프트 버전별로 따로 보정해 보고, 같은 오판 통과율 아래 어느 쪽이 검수량을 더 줄이는지 견준다.
 *
 * <p>단순 일치율만 보면 버전 비교가 어긋날 수 있다.
 * 일치율이 조금 낮아도 확신도가 잘 벌어져 있으면 더 많이 자동 확정할 수 있기 때문이다.
 * 그래서 비교 기준을 일치율이 아니라 "같은 안전선에서의 자동 확정 비율"로 둔다.
 *
 * @author hjjang
 */
public final class PromptVersionComparison {

    private PromptVersionComparison() {
    }

    public static List<PromptVersionOutcome> across(Collection<JudgmentRecord> records,
                                                    CalibrationSettings settings,
                                                    double calibrationRatio,
                                                    long seed) {
        Map<String, List<JudgmentRecord>> byVersion = new TreeMap<>();
        for (JudgmentRecord record : records) {
            if (!record.isComparable()) {
                continue;
            }
            byVersion.computeIfAbsent(record.promptVersion(), version -> new ArrayList<>()).add(record);
        }

        PolicyCalibrator calibrator = new PolicyCalibrator();
        PolicyEvaluator evaluator = new PolicyEvaluator();
        List<PromptVersionOutcome> outcomes = new ArrayList<>();
        for (Map.Entry<String, List<JudgmentRecord>> entry : byVersion.entrySet()) {
            List<JudgmentRecord> versionRecords = entry.getValue();
            DatasetSplit split = DatasetSplit.holdout(versionRecords, calibrationRatio, seed);
            CalibrationPolicy policy = calibrator.calibratePerItem(split.calibrationSet(), settings);
            PolicyEvaluation evaluation = evaluator.evaluate(policy, split.holdoutSet());

            int alwaysReview = (int) policy.itemPolicies().stream().filter(ItemPolicy::alwaysReview).count();
            outcomes.add(new PromptVersionOutcome(
                    entry.getKey(),
                    tally(versionRecords),
                    evaluation,
                    policy.itemPolicies().size() - alwaysReview,
                    alwaysReview));
        }
        return outcomes;
    }

    private static DisagreementStats tally(List<JudgmentRecord> records) {
        long disagreements = records.stream().filter(JudgmentRecord::disagrees).count();
        return new DisagreementStats(records.size(), disagreements);
    }
}
