package io.github.hjjang.calibration.policy;

import io.github.hjjang.calibration.measure.DisagreementStats;

/**
 * 보정 기준.
 *
 * @param targetEscapeRate 자동 확정 구간에서 허용할 오판 통과율 상한
 * @param minSamples       항목을 보정하기 위해 필요한 최소 대조 표본 수
 * @param z                불일치 비율 상한을 구할 때 쓰는 신뢰 수준 분위수
 *
 * @author hjjang
 */
public record CalibrationSettings(double targetEscapeRate, int minSamples, double z) {

    public CalibrationSettings {
        if (targetEscapeRate <= 0.0 || targetEscapeRate >= 1.0) {
            throw new IllegalArgumentException(
                    "[calibration] 목표 통과율은 0과 1 사이여야 합니다: " + targetEscapeRate);
        }
        if (minSamples < 1) {
            throw new IllegalArgumentException("[calibration] 최소 표본 수는 1 이상이어야 합니다.");
        }
    }

    /** 오판 통과율 1%, 최소 표본 30건, 95% 신뢰 수준. */
    public static CalibrationSettings defaults() {
        return new CalibrationSettings(0.01, 30, DisagreementStats.DEFAULT_Z);
    }

    public CalibrationSettings withTargetEscapeRate(double targetEscapeRate) {
        return new CalibrationSettings(targetEscapeRate, minSamples, z);
    }

    public CalibrationSettings withMinSamples(int minSamples) {
        return new CalibrationSettings(targetEscapeRate, minSamples, z);
    }
}
