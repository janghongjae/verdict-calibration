package io.github.hjjang.calibration.report;

import io.github.hjjang.calibration.measure.DisagreementStats;

/**
 * 프롬프트 버전 하나의 성적.
 *
 * <p>버전 간 비교를 할 수 있어야 프롬프트 개선이 추측이 아니라 검증이 된다.
 * 어떤 버전으로 만든 판정인지 남지 않으면, 기준을 바꾼 뒤의 통계를 신뢰할 근거가 사라진다.
 *
 * @param calibratedItems  자동 확정 기준이 잡힌 항목 수
 * @param alwaysReviewItems 기준을 잡지 못해 전건 검수로 남은 항목 수
 *
 * @author hjjang
 */
public record PromptVersionOutcome(
        String promptVersion,
        DisagreementStats overall,
        PolicyEvaluation evaluation,
        int calibratedItems,
        int alwaysReviewItems) {
}
