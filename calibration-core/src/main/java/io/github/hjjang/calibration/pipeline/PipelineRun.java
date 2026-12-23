package io.github.hjjang.calibration.pipeline;

import java.util.List;
import java.util.Map;

/**
 * 한 번 돌린 결과.
 *
 * @param completed 모든 단계를 통과한 대상
 * @param parked    사람이 이어받아야 할 대상
 * @param dropped   볼 필요가 없어 제외된 대상
 * @param timings   단계별 소요 시간
 *
 * @author hjjang
 */
public record PipelineRun<T>(
        List<T> completed,
        List<ParkedSubject<T>> parked,
        List<ParkedSubject<T>> dropped,
        Map<String, StageTiming> timings) {

    public int totalHandled() {
        return completed.size() + parked.size() + dropped.size();
    }

    /** 예외로 빠진 건. 예상하지 못한 데이터가 어디에 있었는지 가리킨다. */
    public List<ParkedSubject<T>> failures() {
        return parked.stream().filter(ParkedSubject::failed).toList();
    }
}
