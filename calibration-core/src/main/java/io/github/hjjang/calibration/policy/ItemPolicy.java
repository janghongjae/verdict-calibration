package io.github.hjjang.calibration.policy;

import io.github.hjjang.calibration.measure.DisagreementStats;

/**
 * 한 항목에 대해 산출된 자동 확정 기준.
 *
 * @param confidenceThreshold 이 값 이상이면 자동 확정. {@code alwaysReview}면 의미 없음
 * @param overall             항목 전체의 대조 결과
 * @param withinAutoZone      자동 확정 구간 안에서의 대조 결과
 * @param coverage            항목 전체 중 자동 확정 구간이 차지하는 비율
 * @param basis               이 기준이 나온 근거 한 줄
 *
 * @author hjjang
 */
public record ItemPolicy(
        String itemCode,
        double confidenceThreshold,
        boolean alwaysReview,
        DisagreementStats overall,
        DisagreementStats withinAutoZone,
        double coverage,
        String basis) {

    public static ItemPolicy alwaysReview(String itemCode, DisagreementStats overall, String basis) {
        return new ItemPolicy(itemCode, Double.POSITIVE_INFINITY, true,
                overall, DisagreementStats.empty(), 0.0, basis);
    }
}
