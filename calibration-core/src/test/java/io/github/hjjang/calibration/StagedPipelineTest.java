package io.github.hjjang.calibration;

import io.github.hjjang.calibration.pipeline.ParkedSubject;
import io.github.hjjang.calibration.pipeline.PipelineRun;
import io.github.hjjang.calibration.pipeline.Stage;
import io.github.hjjang.calibration.pipeline.StageOutcome;
import io.github.hjjang.calibration.pipeline.StagedPipeline;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 예외 한 건이 라인 전체를 멈추지 않는지.
 *
 * @author hjjang
 */
class StagedPipelineTest {

    private static Stage<String> stage(String name, java.util.function.Function<String, StageOutcome<String>> body) {
        return new Stage<>() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public StageOutcome<String> apply(String subject) {
                return body.apply(subject);
            }
        };
    }

    @Test
    @DisplayName("한 건이 예외로 터져도 나머지는 끝까지 흐른다")
    void oneFailureDoesNotStopTheLine() {
        AtomicInteger reached = new AtomicInteger();
        StagedPipeline<String> pipeline = StagedPipeline.of(
                stage("판정", subject -> {
                    if (subject.equals("bad")) {
                        throw new IllegalStateException("예상하지 못한 입력");
                    }
                    return StageOutcome.proceed(subject);
                }),
                stage("출고", subject -> {
                    reached.incrementAndGet();
                    return StageOutcome.proceed(subject);
                }));

        PipelineRun<String> run = pipeline.run(List.of("a", "bad", "b", "c"));

        assertThat(run.completed()).containsExactly("a", "b", "c");
        assertThat(reached.get()).isEqualTo(3);
        assertThat(run.failures()).hasSize(1);
        ParkedSubject<String> failed = run.failures().get(0);
        assertThat(failed.subject()).isEqualTo("bad");
        assertThat(failed.stage()).isEqualTo("판정");
        assertThat(failed.reason()).contains("예상하지 못한 입력");
    }

    @Test
    @DisplayName("사람이 이어받을 건은 어느 단계에서 빠졌는지와 함께 남는다")
    void parkedSubjectsCarryTheirStage() {
        StagedPipeline<String> pipeline = StagedPipeline.of(
                stage("선별", subject -> subject.startsWith("dup")
                        ? StageOutcome.drop(subject, "이미 처리된 건")
                        : StageOutcome.proceed(subject)),
                stage("검토", subject -> subject.equals("odd")
                        ? StageOutcome.park(subject, "자동으로 판단할 수 없음")
                        : StageOutcome.proceed(subject)));

        PipelineRun<String> run = pipeline.run(List.of("a", "dup-1", "odd", "b"));

        assertThat(run.completed()).containsExactly("a", "b");
        assertThat(run.dropped()).singleElement()
                .satisfies(dropped -> {
                    assertThat(dropped.subject()).isEqualTo("dup-1");
                    assertThat(dropped.stage()).isEqualTo("선별");
                });
        assertThat(run.parked()).singleElement()
                .satisfies(parked -> {
                    assertThat(parked.subject()).isEqualTo("odd");
                    assertThat(parked.stage()).isEqualTo("검토");
                    assertThat(parked.failed()).isFalse();
                });
        assertThat(run.totalHandled()).isEqualTo(4);
    }

    @Test
    @DisplayName("단계별 호출 수와 소요 시간이 남는다")
    void timingsAreRecordedPerStage() {
        StagedPipeline<String> pipeline = StagedPipeline.of(
                stage("앞단", StageOutcome::proceed),
                stage("뒷단", subject -> subject.equals("stop")
                        ? StageOutcome.park(subject, "중단")
                        : StageOutcome.proceed(subject)));

        PipelineRun<String> run = pipeline.run(List.of("a", "stop", "b"));

        assertThat(run.timings().get("앞단").invocations()).isEqualTo(3);
        assertThat(run.timings().get("뒷단").invocations()).isEqualTo(3);
        assertThat(run.timings().get("앞단").elapsedNanos()).isPositive();
    }

    @Test
    @DisplayName("뒤 단계에서 빠지면 그 뒤 단계는 호출되지 않는다")
    void laterStagesAreSkippedAfterParking() {
        AtomicInteger lastStageCalls = new AtomicInteger();
        StagedPipeline<String> pipeline = StagedPipeline.of(
                stage("앞단", subject -> StageOutcome.park(subject, "전부 보류")),
                stage("뒷단", subject -> {
                    lastStageCalls.incrementAndGet();
                    return StageOutcome.proceed(subject);
                }));

        PipelineRun<String> run = pipeline.run(List.of("a", "b"));

        assertThat(run.completed()).isEmpty();
        assertThat(run.parked()).hasSize(2);
        assertThat(lastStageCalls.get()).isZero();
        assertThat(run.timings().get("뒷단").invocations()).isZero();
    }
}
