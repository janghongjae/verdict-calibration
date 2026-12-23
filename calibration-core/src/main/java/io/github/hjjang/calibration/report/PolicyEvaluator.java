package io.github.hjjang.calibration.report;

import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.model.Routing;
import io.github.hjjang.calibration.policy.CalibrationPolicy;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * 정책을 기록에 적용해 보고 결과를 센다.
 *
 * @author hjjang
 */
public class PolicyEvaluator {

    public PolicyEvaluation evaluate(CalibrationPolicy policy, Collection<JudgmentRecord> records) {
        PolicyEvaluation total = PolicyEvaluation.empty();
        for (JudgmentRecord record : records) {
            if (!record.isComparable()) {
                continue;
            }
            total = total.plus(scoreOne(policy, record));
        }
        return total;
    }

    /** 항목별로 나눠 센다. 어떤 항목이 검수량을 끌어올리는지 드러난다. */
    public Map<String, ItemEvaluation> evaluateByItem(CalibrationPolicy policy,
                                                      Collection<JudgmentRecord> records) {
        Map<String, PolicyEvaluation> tallies = new TreeMap<>();
        for (JudgmentRecord record : records) {
            if (!record.isComparable()) {
                continue;
            }
            tallies.merge(record.itemCode(), scoreOne(policy, record), PolicyEvaluation::plus);
        }
        Map<String, ItemEvaluation> byItem = new LinkedHashMap<>();
        tallies.forEach((itemCode, evaluation) ->
                byItem.put(itemCode, new ItemEvaluation(itemCode, policy.policyFor(itemCode), evaluation)));
        return byItem;
    }

    private PolicyEvaluation scoreOne(CalibrationPolicy policy, JudgmentRecord record) {
        Routing routing = policy.route(record);
        boolean wrong = record.disagrees();
        if (routing.autoConfirmed()) {
            return new PolicyEvaluation(1, 1, 0, wrong ? 1 : 0, 0);
        }
        return new PolicyEvaluation(1, 0, 1, 0, wrong ? 1 : 0);
    }
}
