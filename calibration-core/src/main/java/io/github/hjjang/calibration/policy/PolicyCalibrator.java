package io.github.hjjang.calibration.policy;

import io.github.hjjang.calibration.measure.DisagreementStats;
import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.model.Verdict;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 대조 기록에서 자동 확정 기준을 끌어낸다.
 *
 * <p>임계값을 사람이 정하지 않는다는 점이 핵심이다.
 * 목표 오판 통과율만 정해 두면, 그 선을 지키면서 검수 대상을 가장 많이 줄이는 임계값을 데이터가 고른다.
 *
 * @author hjjang
 */
public class PolicyCalibrator {

    /**
     * 항목마다 임계값을 따로 잡는다.
     *
     * <p>항목별 난이도 편차가 크면 하나의 기준으로는 정확도와 처리량을 동시에 만족시킬 수 없다.
     * 쉬운 항목에 맞추면 어려운 항목의 오판이 새 나가고, 어려운 항목에 맞추면 쉬운 항목까지 전부 사람이 다시 본다.
     */
    public CalibrationPolicy calibratePerItem(Collection<JudgmentRecord> records,
                                              CalibrationSettings settings) {
        Map<String, List<JudgmentRecord>> byItemCode = groupComparableByItemCode(records);
        Map<String, ItemPolicy> policies = new LinkedHashMap<>();
        for (Map.Entry<String, List<JudgmentRecord>> entry : byItemCode.entrySet()) {
            policies.put(entry.getKey(), deriveItemPolicy(entry.getKey(), entry.getValue(), settings));
        }
        return new CalibrationPolicy(policies, settings);
    }

    /**
     * 모든 항목에 같은 임계값 하나를 적용한다. 항목별 보정과 견주기 위한 기준선이다.
     */
    public CalibrationPolicy calibrateUniform(Collection<JudgmentRecord> records,
                                              CalibrationSettings settings) {
        Map<String, List<JudgmentRecord>> byItemCode = groupComparableByItemCode(records);
        List<JudgmentRecord> pooled = new ArrayList<>();
        byItemCode.values().forEach(pooled::addAll);

        Double threshold = findLowestSafeThreshold(autoDecidable(pooled), settings);
        Map<String, ItemPolicy> policies = new LinkedHashMap<>();
        for (Map.Entry<String, List<JudgmentRecord>> entry : byItemCode.entrySet()) {
            List<JudgmentRecord> group = entry.getValue();
            DisagreementStats overall = tally(group);
            if (threshold == null) {
                policies.put(entry.getKey(), ItemPolicy.alwaysReview(entry.getKey(), overall,
                        "전체 공통 임계값으로는 목표 오판 통과율을 만족하지 못함"));
                continue;
            }
            List<JudgmentRecord> zone = autoDecidable(group).stream()
                    .filter(record -> record.confidence() >= threshold)
                    .toList();
            policies.put(entry.getKey(), new ItemPolicy(entry.getKey(), threshold, false,
                    overall, tally(zone), coverage(zone.size(), group.size()),
                    "전체 공통 임계값 %.3f 적용".formatted(threshold)));
        }
        return new CalibrationPolicy(policies, settings);
    }

    private ItemPolicy deriveItemPolicy(String itemCode, List<JudgmentRecord> group,
                                        CalibrationSettings settings) {
        DisagreementStats overall = tally(group);
        if (group.size() < settings.minSamples()) {
            return ItemPolicy.alwaysReview(itemCode, overall,
                    "대조 표본 %d건으로 최소 %d건에 못 미침".formatted(group.size(), settings.minSamples()));
        }
        List<JudgmentRecord> candidates = autoDecidable(group);
        if (candidates.isEmpty()) {
            return ItemPolicy.alwaysReview(itemCode, overall, "자동으로 결론이 나는 판정이 없음");
        }
        Double threshold = findLowestSafeThreshold(candidates, settings);
        if (threshold == null) {
            return ItemPolicy.alwaysReview(itemCode, overall,
                    "어떤 임계값에서도 목표 오판 통과율 %.2f%%를 만족하지 못함"
                            .formatted(settings.targetEscapeRate() * 100));
        }
        List<JudgmentRecord> zone = candidates.stream()
                .filter(record -> record.confidence() >= threshold)
                .toList();
        return new ItemPolicy(itemCode, threshold, false, overall, tally(zone),
                coverage(zone.size(), group.size()),
                "불일치 상한 %.2f%% ≤ 목표 %.2f%%".formatted(
                        tally(zone).upperBound(settings.z()) * 100, settings.targetEscapeRate() * 100));
    }

    /**
     * 목표 오판 통과율을 지키면서 가장 많이 자동 확정할 수 있는 임계값을 찾는다.
     *
     * <p>확신도 내림차순으로 훑으며 경계마다 구간 전체를 평가한다.
     * 임계값을 낮출수록 자동 확정 범위가 넓어지므로, 조건을 만족하는 것 중 가장 낮은 값을 택한다.
     *
     * <p>조건을 한 번 어겼다고 멈추지 않는다. 확신도가 낮은 구간에 우연히 맞춘 건이 몰리면
     * 불일치율이 일시적으로 꺾였다 다시 오를 수 있어, 끝까지 훑어야 실제로 가장 넓은 구간을 찾는다.
     *
     * @return 만족하는 임계값이 없으면 {@code null}
     */
    private Double findLowestSafeThreshold(List<JudgmentRecord> candidates, CalibrationSettings settings) {
        List<JudgmentRecord> sorted = new ArrayList<>(candidates);
        sorted.sort(Comparator.comparingDouble(JudgmentRecord::confidence).reversed());

        Double safest = null;
        long samples = 0;
        long disagreements = 0;
        for (int i = 0; i < sorted.size(); i++) {
            samples++;
            if (sorted.get(i).disagrees()) {
                disagreements++;
            }
            boolean atBoundary = i == sorted.size() - 1
                    || sorted.get(i + 1).confidence() != sorted.get(i).confidence();
            if (!atBoundary) {
                continue;
            }
            DisagreementStats zone = new DisagreementStats(samples, disagreements);
            if (zone.upperBound(settings.z()) <= settings.targetEscapeRate()) {
                safest = sorted.get(i).confidence();
            }
        }
        return safest;
    }

    private Map<String, List<JudgmentRecord>> groupComparableByItemCode(Collection<JudgmentRecord> records) {
        Map<String, List<JudgmentRecord>> grouped = new TreeMap<>();
        for (JudgmentRecord record : records) {
            if (!record.isComparable()) {
                continue;
            }
            grouped.computeIfAbsent(record.itemCode(), code -> new ArrayList<>()).add(record);
        }
        return grouped;
    }

    /** 자동 확정 후보가 될 수 있는 기록. 결론을 내지 못한 판정은 애초에 대상이 아니다. */
    private List<JudgmentRecord> autoDecidable(List<JudgmentRecord> records) {
        return records.stream()
                .filter(record -> record.autoVerdict() != Verdict.INCONCLUSIVE)
                .toList();
    }

    private DisagreementStats tally(List<JudgmentRecord> records) {
        long disagreements = records.stream().filter(JudgmentRecord::disagrees).count();
        return new DisagreementStats(records.size(), disagreements);
    }

    private double coverage(int zoneSize, int groupSize) {
        return groupSize == 0 ? 0.0 : (double) zoneSize / groupSize;
    }
}
