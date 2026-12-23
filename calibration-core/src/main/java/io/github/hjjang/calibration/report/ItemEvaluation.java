package io.github.hjjang.calibration.report;

import io.github.hjjang.calibration.policy.ItemPolicy;

/**
 * 항목 하나에 대한 정책 적용 결과.
 *
 * @param policy 적용된 기준. 보정된 적 없는 항목이면 {@code null}
 *
 * @author hjjang
 */
public record ItemEvaluation(String itemCode, ItemPolicy policy, PolicyEvaluation evaluation) {
}
