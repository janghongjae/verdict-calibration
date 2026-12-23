package io.github.hjjang.calibration.measure;

import io.github.hjjang.calibration.model.JudgmentRecord;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 보정에 쓸 기록과 검증에 쓸 기록을 나눈다.
 *
 * <p>같은 기록으로 임계값을 정하고 그 임계값을 평가하면 수치가 좋게 나올 수밖에 없다.
 * 기준을 세운 적 없는 기록에서도 목표 통과율이 지켜지는지 봐야 실제로 쓸 수 있는 기준인지 알 수 있다.
 *
 * @author hjjang
 */
public record DatasetSplit(List<JudgmentRecord> calibrationSet, List<JudgmentRecord> holdoutSet) {

    /**
     * @param calibrationRatio 보정에 쓸 비율 (0.0 ~ 1.0)
     * @param seed             같은 씨앗이면 같은 분할이 나온다
     */
    public static DatasetSplit holdout(Collection<JudgmentRecord> records,
                                       double calibrationRatio, long seed) {
        if (calibrationRatio <= 0.0 || calibrationRatio >= 1.0) {
            throw new IllegalArgumentException(
                    "[calibration] 분할 비율은 0과 1 사이여야 합니다: " + calibrationRatio);
        }
        List<JudgmentRecord> shuffled = new ArrayList<>(records);
        Collections.shuffle(shuffled, new Random(seed));
        int boundary = (int) Math.round(shuffled.size() * calibrationRatio);
        return new DatasetSplit(
                List.copyOf(shuffled.subList(0, boundary)),
                List.copyOf(shuffled.subList(boundary, shuffled.size())));
    }
}
