package io.github.hjjang.calibration.pipeline;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 대상을 단계 순서대로 흘려보낸다.
 *
 * <p>자동화 공정에서 가장 위험한 것은 예상하지 못한 데이터 한 건이 전체 처리를 막는 상황이다.
 * 여기서는 단계가 예외를 던져도 그 대상만 빠지고 나머지는 계속 흐른다.
 * 빠진 건은 단계 이름과 사유를 달고 남아, 담당자가 어느 지점을 이어받아야 하는지 바로 보인다.
 *
 * @author hjjang
 */
public class StagedPipeline<T> {

    private final List<Stage<T>> stages;

    public StagedPipeline(List<Stage<T>> stages) {
        if (stages == null || stages.isEmpty()) {
            throw new IllegalArgumentException("[calibration] 단계가 하나도 없습니다.");
        }
        this.stages = List.copyOf(stages);
    }

    @SafeVarargs
    public static <T> StagedPipeline<T> of(Stage<T>... stages) {
        return new StagedPipeline<>(List.of(stages));
    }

    public PipelineRun<T> run(Collection<T> subjects) {
        List<T> completed = new ArrayList<>();
        List<ParkedSubject<T>> parked = new ArrayList<>();
        List<ParkedSubject<T>> dropped = new ArrayList<>();
        Map<String, StageTiming> timings = new LinkedHashMap<>();
        stages.forEach(stage -> timings.put(stage.name(), StageTiming.empty(stage.name())));

        for (T subject : subjects) {
            T current = subject;
            boolean stillFlowing = true;
            for (Stage<T> stage : stages) {
                long startedAt = System.nanoTime();
                StageOutcome<T> outcome;
                try {
                    outcome = stage.apply(current);
                } catch (Exception e) {
                    // 돌발 데이터 한 건이 라인을 막지 않도록, 그 대상만 빼고 사유를 남긴다.
                    outcome = null;
                    parked.add(new ParkedSubject<>(current, stage.name(), describe(e), e));
                } finally {
                    timings.computeIfPresent(stage.name(),
                            (name, timing) -> timing.plus(System.nanoTime() - startedAt));
                }
                if (outcome == null) {
                    stillFlowing = false;
                    break;
                }
                if (outcome.disposition() == Disposition.PARK) {
                    parked.add(ParkedSubject.of(outcome.subject(), stage.name(), outcome.reason()));
                    stillFlowing = false;
                    break;
                }
                if (outcome.disposition() == Disposition.DROP) {
                    dropped.add(ParkedSubject.of(outcome.subject(), stage.name(), outcome.reason()));
                    stillFlowing = false;
                    break;
                }
                current = outcome.subject();
            }
            if (stillFlowing) {
                completed.add(current);
            }
        }
        return new PipelineRun<>(completed, parked, dropped, timings);
    }

    private String describe(Exception e) {
        String message = e.getMessage();
        return message == null || message.isEmpty()
                ? e.getClass().getSimpleName()
                : e.getClass().getSimpleName() + ": " + message;
    }
}
