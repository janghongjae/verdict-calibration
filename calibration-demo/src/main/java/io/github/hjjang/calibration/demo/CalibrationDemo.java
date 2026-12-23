package io.github.hjjang.calibration.demo;

import io.github.hjjang.calibration.measure.DatasetSplit;
import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.pipeline.ParkedSubject;
import io.github.hjjang.calibration.pipeline.PipelineRun;
import io.github.hjjang.calibration.pipeline.StageTiming;
import io.github.hjjang.calibration.pipeline.StagedPipeline;
import io.github.hjjang.calibration.policy.CalibrationPolicy;
import io.github.hjjang.calibration.policy.CalibrationSettings;
import io.github.hjjang.calibration.policy.PolicyCalibrator;
import io.github.hjjang.calibration.report.ItemEvaluation;
import io.github.hjjang.calibration.report.PolicyEvaluation;
import io.github.hjjang.calibration.report.PolicyEvaluator;
import io.github.hjjang.calibration.report.PromptVersionComparison;
import io.github.hjjang.calibration.report.ReportRenderer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 합성 대조 기록으로 보정 결과를 출력한다.
 *
 * @author hjjang
 */
public final class CalibrationDemo {

    private static final long SEED = 2026L;

    public static void main(String[] args) {
        List<JudgmentRecord> dataset = SyntheticJudgments.dataset(1_200, 0.40, SEED);
        CalibrationSettings settings = CalibrationSettings.defaults();
        DatasetSplit split = DatasetSplit.holdout(dataset, 0.7, SEED);

        PolicyCalibrator calibrator = new PolicyCalibrator();
        PolicyEvaluator evaluator = new PolicyEvaluator();
        ReportRenderer renderer = new ReportRenderer();

        CalibrationPolicy uniform = calibrator.calibrateUniform(split.calibrationSet(), settings);
        CalibrationPolicy perItem = calibrator.calibratePerItem(split.calibrationSet(), settings);

        PolicyEvaluation uniformResult = evaluator.evaluate(uniform, split.holdoutSet());
        PolicyEvaluation perItemResult = evaluator.evaluate(perItem, split.holdoutSet());
        Map<String, ItemEvaluation> byItem = evaluator.evaluateByItem(perItem, split.holdoutSet());

        System.out.println(summary(dataset, split, settings));
        System.out.println(renderer.renderComparison(settings, uniformResult, perItemResult));
        System.out.println(renderer.renderItemPolicies(perItem, byItem));
        System.out.println(renderer.renderVersions(
                PromptVersionComparison.across(dataset, settings, 0.7, SEED)));
        System.out.println(runPipeline(perItem, split.holdoutSet()));
    }

    private static String pad(String text, int width) {
        return text + " ".repeat(Math.max(0, width - width(text)));
    }

    private static String padLeft(String text, int width) {
        return " ".repeat(Math.max(0, width - width(text))) + text;
    }

    /** 한글은 고정폭 글꼴에서 두 칸을 차지한다. */
    private static int width(String text) {
        int total = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            total += (c >= 0xAC00 && c <= 0xD7A3) || (c >= 0x2E80 && c <= 0xA4CF) ? 2 : 1;
        }
        return total;
    }

    private static String summary(List<JudgmentRecord> dataset, DatasetSplit split,
                                  CalibrationSettings settings) {
        return """
                합성 대조 기록 %,d건 (항목 %d개 × 프롬프트 버전 2종)
                보정셋 %,d건 / 검증셋 %,d건 — 기준은 보정셋에서만 세우고 검증셋에서 확인
                목표 오판 통과율 %.2f%% · 최소 표본 %d건 · 신뢰 수준 95%%
                """.formatted(
                dataset.size(), SyntheticJudgments.itemCodes().size(),
                split.calibrationSet().size(), split.holdoutSet().size(),
                settings.targetEscapeRate() * 100, settings.minSamples());
    }

    /** 보정 정책을 단계 분리 공정에 끼워 넣고 한 번 돌린다. */
    private static String runPipeline(CalibrationPolicy policy, List<JudgmentRecord> records) {
        Map<String, JudgmentRecord> judgments = new LinkedHashMap<>();
        List<ReviewSubject> subjects = new ArrayList<>();
        int index = 0;
        for (JudgmentRecord record : records) {
            judgments.put(record.subjectId(), record);
            subjects.add(ReviewSubject.pending(record.subjectId(), record.itemCode(), index % 50 == 0));
            index++;
        }
        // 판정 결과가 비어 있는 돌발 건. 라인을 멈추지 않고 혼자 빠지는지 본다.
        subjects.add(ReviewSubject.pending("MISSING-1", "ITEM-A", false));

        StagedPipeline<ReviewSubject> pipeline = StagedPipeline.of(
                ReviewStages.dropAlreadyHandled(),
                ReviewStages.attachJudgment(judgments),
                ReviewStages.applyGate(policy),
                ReviewStages.release());
        PipelineRun<ReviewSubject> run = pipeline.run(subjects);

        StringBuilder out = new StringBuilder();
        out.append("단계 분리 공정 1회 실행\n").append("─".repeat(84)).append('\n');
        out.append(String.format("투입 %,d건 → 출고 %,d건 / 검수 대기 %,d건 / 중복 제외 %,d건 / 예외 %,d건%n",
                run.totalHandled(), run.completed().size(),
                run.parked().size() - run.failures().size(),
                run.dropped().size(), run.failures().size()));
        out.append('\n').append(pad("단계", 14)).append(padLeft("호출", 10))
                .append(padLeft("평균 소요", 16)).append('\n');
        for (StageTiming timing : run.timings().values()) {
            out.append(pad(timing.stage(), 14))
                    .append(padLeft("%,d".formatted(timing.invocations()), 10))
                    .append(padLeft("%,d ns".formatted(timing.averagePerSubject().toNanos()), 16))
                    .append('\n');
        }
        if (!run.failures().isEmpty()) {
            ParkedSubject<ReviewSubject> failure = run.failures().get(0);
            out.append('\n').append(String.format("예외로 빠진 건: %s (단계: %s) — %s%n",
                    failure.subject().subjectId(), failure.stage(), failure.reason()));
            out.append("→ 이 한 건 때문에 나머지가 멈추지 않았다.\n");
        }
        out.append("─".repeat(84)).append('\n');
        return out.toString();
    }
}
