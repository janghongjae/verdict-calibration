package io.github.hjjang.calibration.pipeline;

/**
 * 한 단계의 처리 결과.
 *
 * @author hjjang
 */
public record StageOutcome<T>(Disposition disposition, T subject, String reason) {

    public static <T> StageOutcome<T> proceed(T subject) {
        return new StageOutcome<>(Disposition.PROCEED, subject, null);
    }

    /** 돌발 상황을 사람에게 넘긴다. 담당자가 화면에서 처리하는 동안 나머지는 계속 흐른다. */
    public static <T> StageOutcome<T> park(T subject, String reason) {
        return new StageOutcome<>(Disposition.PARK, subject, reason);
    }

    public static <T> StageOutcome<T> drop(T subject, String reason) {
        return new StageOutcome<>(Disposition.DROP, subject, reason);
    }
}
