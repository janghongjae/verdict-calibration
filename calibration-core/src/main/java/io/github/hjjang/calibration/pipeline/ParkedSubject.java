package io.github.hjjang.calibration.pipeline;

/**
 * 흐름에서 빠진 대상과 그 자리.
 *
 * @param stage  빠져나온 단계
 * @param reason 빠진 사유
 * @param cause  예외로 빠진 경우의 원인. 그 외에는 {@code null}
 *
 * @author hjjang
 */
public record ParkedSubject<T>(T subject, String stage, String reason, Throwable cause) {

    public static <T> ParkedSubject<T> of(T subject, String stage, String reason) {
        return new ParkedSubject<>(subject, stage, reason, null);
    }

    public boolean failed() {
        return cause != null;
    }
}
