package io.github.hjjang.calibration;

import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.model.Verdict;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 테스트용 대조 기록 생성기.
 *
 * <p>확신도와 정확도가 실제로 상관을 갖도록 만든다.
 * 둘이 무관하면 임계값을 어디에 두든 결과가 같아져 보정 자체가 의미를 잃는다.
 *
 * @author hjjang
 */
final class JudgmentFixtures {

    private JudgmentFixtures() {
    }

    /**
     * @param errorRate  자동 판정이 어긋나는 비율
     * @param wrongMax   어긋난 판정이 가질 수 있는 확신도 상한
     * @param correctMin 맞은 판정이 가질 수 있는 확신도 하한
     */
    static List<JudgmentRecord> item(String itemCode, String promptVersion, int count,
                                     double errorRate, double wrongMax, double correctMin, long seed) {
        Random random = new Random(seed);
        List<JudgmentRecord> records = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            boolean wrong = random.nextDouble() < errorRate;
            double confidence = wrong
                    ? 0.30 + random.nextDouble() * (wrongMax - 0.30)
                    : correctMin + random.nextDouble() * (1.0 - correctMin);
            Verdict auto = random.nextBoolean() ? Verdict.PASS : Verdict.FAIL;
            Verdict settled = wrong ? opposite(auto) : auto;
            records.add(new JudgmentRecord(itemCode, itemCode + "-" + i, promptVersion,
                    auto, round(confidence), settled));
        }
        return records;
    }

    static JudgmentRecord inconclusive(String itemCode, String subjectId, String promptVersion) {
        return new JudgmentRecord(itemCode, subjectId, promptVersion,
                Verdict.INCONCLUSIVE, 0.99, Verdict.PASS);
    }

    private static Verdict opposite(Verdict verdict) {
        return verdict == Verdict.PASS ? Verdict.FAIL : Verdict.PASS;
    }

    /** 확신도를 소수 셋째 자리로 끊어 경계값이 실제로 겹치게 한다. */
    private static double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }
}
