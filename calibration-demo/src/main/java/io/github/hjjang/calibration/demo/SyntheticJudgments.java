package io.github.hjjang.calibration.demo;

import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.model.Verdict;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 보정 동작을 보여 주기 위한 합성 대조 기록.
 *
 * <p>실제 모델을 부르지 않는다. 보정이 다루는 것은 판정의 내용이 아니라
 * "확신도와 정확도가 어떤 관계인가"이고, 그 관계만 재현하면 같은 결론을 볼 수 있다.
 * 외부 호출이 없으니 누가 돌려도 같은 수치가 나온다.
 *
 * @author hjjang
 */
final class SyntheticJudgments {

    /** 항목마다 난이도가 다르다는 점이 보정이 필요한 이유 자체다. */
    private record ItemProfile(String itemCode, String label, double errorRate,
                               double wrongMax, double correctMin) {
    }

    private static final List<ItemProfile> PROFILES = List.of(
            new ItemProfile("ITEM-A", "형식 요건", 0.02, 0.55, 0.82),
            new ItemProfile("ITEM-B", "수치 일치", 0.05, 0.60, 0.78),
            new ItemProfile("ITEM-C", "항목 분류", 0.09, 0.68, 0.70),
            new ItemProfile("ITEM-D", "맥락 판단", 0.20, 0.88, 0.55),
            new ItemProfile("ITEM-E", "의도 추론", 0.33, 0.96, 0.38));

    private SyntheticJudgments() {
    }

    /**
     * @param improvement 뒤 버전에서 줄어드는 오류 비율. 프롬프트 개선을 흉내 낸다
     */
    static List<JudgmentRecord> dataset(int perItemPerVersion, double improvement, long seed) {
        Random random = new Random(seed);
        List<JudgmentRecord> records = new ArrayList<>();
        for (ItemProfile profile : PROFILES) {
            records.addAll(generate(profile, "v1", perItemPerVersion, 1.0, random));
            records.addAll(generate(profile, "v2", perItemPerVersion, 1.0 - improvement, random));
        }
        return records;
    }

    static String labelOf(String itemCode) {
        return PROFILES.stream()
                .filter(profile -> profile.itemCode().equals(itemCode))
                .map(ItemProfile::label)
                .findFirst()
                .orElse("-");
    }

    static List<String> itemCodes() {
        return PROFILES.stream().map(ItemProfile::itemCode).toList();
    }

    private static List<JudgmentRecord> generate(ItemProfile profile, String promptVersion,
                                                 int count, double errorScale, Random random) {
        double errorRate = profile.errorRate() * errorScale;
        List<JudgmentRecord> records = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            if (random.nextDouble() < 0.01) {
                // 자동으로는 결론이 나지 않는 건. 확신도와 무관하게 사람이 본다.
                records.add(new JudgmentRecord(profile.itemCode(),
                        profile.itemCode() + "-" + promptVersion + "-" + i, promptVersion,
                        Verdict.INCONCLUSIVE, 0.0, Verdict.PASS));
                continue;
            }
            boolean wrong = random.nextDouble() < errorRate;
            double confidence = wrong
                    ? 0.30 + random.nextDouble() * (profile.wrongMax() - 0.30)
                    : profile.correctMin() + random.nextDouble() * (1.0 - profile.correctMin());
            Verdict auto = random.nextBoolean() ? Verdict.PASS : Verdict.FAIL;
            Verdict settled = wrong ? (auto == Verdict.PASS ? Verdict.FAIL : Verdict.PASS) : auto;
            records.add(new JudgmentRecord(profile.itemCode(),
                    profile.itemCode() + "-" + promptVersion + "-" + i, promptVersion,
                    auto, Math.round(confidence * 1000.0) / 1000.0, settled));
        }
        return records;
    }
}
