package io.github.hjjang.calibration.report;

/**
 * 정책을 기록에 적용했을 때의 결과.
 *
 * <p>두 수치가 서로 당긴다. 자동 확정을 늘리면 검수량은 줄지만 오판이 더 새 나간다.
 * 정책의 값어치는 "오판 통과율을 약속한 선 안에 두면서 검수량을 얼마나 줄였는가"로만 말할 수 있다.
 *
 * @param escapedErrors  자동 확정했으나 사람의 최종 판정과 어긋난 건
 * @param caughtByReview 검수로 넘겨진 것 중 실제로 어긋나 있던 건
 *
 * @author hjjang
 */
public record PolicyEvaluation(
        long total,
        long autoConfirmed,
        long routedToReview,
        long escapedErrors,
        long caughtByReview) {

    public static PolicyEvaluation empty() {
        return new PolicyEvaluation(0, 0, 0, 0, 0);
    }

    public PolicyEvaluation plus(PolicyEvaluation other) {
        return new PolicyEvaluation(
                total + other.total,
                autoConfirmed + other.autoConfirmed,
                routedToReview + other.routedToReview,
                escapedErrors + other.escapedErrors,
                caughtByReview + other.caughtByReview);
    }

    /** 사람을 거치지 않고 확정된 비율. */
    public double automationRate() {
        return total == 0 ? 0.0 : (double) autoConfirmed / total;
    }

    /** 사람이 봐야 하는 비율. */
    public double reviewLoad() {
        return total == 0 ? 0.0 : (double) routedToReview / total;
    }

    /** 자동 확정한 것 중 틀린 비율. 정책이 약속한 선을 지켰는지는 이 값으로 본다. */
    public double escapeRate() {
        return autoConfirmed == 0 ? 0.0 : (double) escapedErrors / autoConfirmed;
    }

    /** 전체 물량 대비 오판이 그대로 나간 비율. */
    public double escapeRateOverall() {
        return total == 0 ? 0.0 : (double) escapedErrors / total;
    }

    /** 실제로 어긋났던 건 중 검수가 잡아낸 비율. */
    public double errorCatchRate() {
        long errors = escapedErrors + caughtByReview;
        return errors == 0 ? 1.0 : (double) caughtByReview / errors;
    }
}
