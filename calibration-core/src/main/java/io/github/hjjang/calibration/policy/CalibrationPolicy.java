package io.github.hjjang.calibration.policy;

import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.model.Routing;
import io.github.hjjang.calibration.model.Verdict;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 항목별 자동 확정 기준을 모아 둔 정책.
 *
 * <p>근거가 없는 항목은 자동 확정하지 않는다. 모르는 항목을 통과시키는 쪽이 아니라
 * 사람에게 보내는 쪽이 기본값이어야, 새 항목이 추가될 때 조용히 오판이 새 나가지 않는다.
 *
 * @author hjjang
 */
public class CalibrationPolicy {

    private final Map<String, ItemPolicy> byItemCode;
    private final CalibrationSettings settings;

    public CalibrationPolicy(Map<String, ItemPolicy> byItemCode, CalibrationSettings settings) {
        this.byItemCode = new LinkedHashMap<>(byItemCode);
        this.settings = settings;
    }

    public Routing route(JudgmentRecord record) {
        return route(record.itemCode(), record.autoVerdict(), record.confidence());
    }

    /**
     * 자동 판정 한 건을 자동 확정할지 검수자에게 보낼지 정한다.
     */
    public Routing route(String itemCode, Verdict autoVerdict, double confidence) {
        if (autoVerdict == Verdict.INCONCLUSIVE) {
            return Routing.toReviewer("자동 판정이 결론을 내지 못함");
        }
        ItemPolicy policy = byItemCode.get(itemCode);
        if (policy == null) {
            return Routing.toReviewer("보정 근거가 없는 항목");
        }
        if (policy.alwaysReview()) {
            return Routing.toReviewer(policy.basis());
        }
        if (confidence >= policy.confidenceThreshold()) {
            return Routing.autoConfirm(
                    "확신도 %.3f ≥ 항목 임계값 %.3f".formatted(confidence, policy.confidenceThreshold()));
        }
        return Routing.toReviewer(
                "확신도 %.3f < 항목 임계값 %.3f".formatted(confidence, policy.confidenceThreshold()));
    }

    /** 해당 항목의 기준. 보정된 적이 없으면 {@code null}. */
    public ItemPolicy policyFor(String itemCode) {
        return byItemCode.get(itemCode);
    }

    public Collection<ItemPolicy> itemPolicies() {
        return byItemCode.values();
    }

    public CalibrationSettings settings() {
        return settings;
    }
}
