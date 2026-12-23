package io.github.hjjang.calibration.pipeline;

import java.time.Duration;

/**
 * 한 단계에서 쓴 시간.
 *
 * <p>구간별로 재 두면 느려졌을 때 어디가 느려졌는지 바로 짚을 수 있다.
 *
 * @author hjjang
 */
public record StageTiming(String stage, long invocations, long elapsedNanos) {

    public static StageTiming empty(String stage) {
        return new StageTiming(stage, 0L, 0L);
    }

    public StageTiming plus(long nanos) {
        return new StageTiming(stage, invocations + 1, elapsedNanos + nanos);
    }

    public Duration elapsed() {
        return Duration.ofNanos(elapsedNanos);
    }

    public Duration averagePerSubject() {
        return invocations == 0 ? Duration.ZERO : Duration.ofNanos(elapsedNanos / invocations);
    }
}
