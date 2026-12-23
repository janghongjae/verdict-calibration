package io.github.hjjang.calibration.measure;

/**
 * 자동 판정과 최종 판정이 어긋난 비율.
 *
 * <p>관측된 비율을 그대로 믿지 않고 상한을 함께 본다.
 * 표본 20건에서 불일치 0건이면 관측 비율은 0이지만, 실제 비율이 0이라는 뜻은 아니다.
 * 그 구분을 하지 않으면 표본이 적은 항목일수록 공격적으로 자동 확정되는 역전이 생긴다.
 *
 * @author hjjang
 */
public record DisagreementStats(long samples, long disagreements) {

    /** 95% 양측 신뢰구간에 해당하는 표준정규 분위수. */
    public static final double DEFAULT_Z = 1.96;

    public DisagreementStats {
        if (samples < 0 || disagreements < 0 || disagreements > samples) {
            throw new IllegalArgumentException(
                    "[calibration] 표본 수와 불일치 수가 맞지 않습니다: " + disagreements + "/" + samples);
        }
    }

    public static DisagreementStats empty() {
        return new DisagreementStats(0L, 0L);
    }

    public DisagreementStats plus(boolean disagreed) {
        return new DisagreementStats(samples + 1, disagreements + (disagreed ? 1 : 0));
    }

    /** 관측된 불일치 비율. */
    public double observedRate() {
        return samples == 0 ? 0.0 : (double) disagreements / samples;
    }

    /** 일치 비율. */
    public double agreementRate() {
        return 1.0 - observedRate();
    }

    /**
     * 불일치 비율의 윌슨 점수 상한.
     *
     * <p>표본이 적으면 상한이 크게 벌어져, 근거가 얕은 항목이 자동 확정 대상으로 올라서지 못한다.
     * 단순 정규근사와 달리 불일치가 0건이어도 상한이 0으로 붕괴하지 않는다.
     */
    public double upperBound(double z) {
        if (samples == 0) {
            return 1.0;
        }
        double n = samples;
        double observed = observedRate();
        double zSquaredOverN = z * z / n;
        double denominator = 1.0 + zSquaredOverN;
        double center = (observed + zSquaredOverN / 2.0) / denominator;
        double margin = z * Math.sqrt(observed * (1.0 - observed) / n + z * z / (4.0 * n * n)) / denominator;
        return Math.min(1.0, center + margin);
    }

    public double upperBound() {
        return upperBound(DEFAULT_Z);
    }
}
