package io.github.hjjang.calibration.report;

import io.github.hjjang.calibration.policy.CalibrationPolicy;
import io.github.hjjang.calibration.policy.CalibrationSettings;
import io.github.hjjang.calibration.policy.ItemPolicy;

import java.util.List;
import java.util.Map;

import static io.github.hjjang.calibration.report.TextTable.left;
import static io.github.hjjang.calibration.report.TextTable.right;

/**
 * 보정 결과를 사람이 읽는 표로 만든다.
 *
 * @author hjjang
 */
public class ReportRenderer {

    private static final String RULE = "─".repeat(84);

    /**
     * 일률 임계값과 항목별 임계값을 같은 검증셋에서 견준다.
     *
     * <p>두 정책 모두 같은 오판 통과율을 목표로 잡았으므로, 차이는 검수량에서만 난다.
     */
    public String renderComparison(CalibrationSettings settings,
                                   PolicyEvaluation uniform,
                                   PolicyEvaluation perItem) {
        StringBuilder out = new StringBuilder();
        out.append("검증셋 기준 비교 (목표 오판 통과율 ")
                .append(percent(settings.targetEscapeRate())).append(")\n");
        out.append(RULE).append('\n');
        out.append(left("정책", 18)).append(right("자동 확정", 18)).append(right("검수 대상", 14))
                .append(right("오판 통과", 14)).append(right("오판 통과율", 16)).append('\n');
        out.append(row("일률 임계값", uniform));
        out.append(row("항목별 임계값", perItem));
        out.append(RULE).append('\n');

        long saved = uniform.routedToReview() - perItem.routedToReview();
        if (uniform.routedToReview() > 0 && saved > 0) {
            double reduction = (double) saved / uniform.routedToReview();
            out.append("→ 같은 안전선에서 검수량 %,d건 감소 (일률 대비 %s)%n"
                    .formatted(saved, percent(reduction)));
        }
        return out.toString();
    }

    public String renderItemPolicies(CalibrationPolicy policy, Map<String, ItemEvaluation> byItem) {
        StringBuilder out = new StringBuilder();
        out.append("항목별 산출 기준\n").append(RULE).append('\n');
        out.append(left("항목", 10)).append(right("표본", 8)).append(right("불일치율", 12))
                .append(right("임계값", 12)).append(right("자동 확정", 14))
                .append("  ").append("근거").append('\n');
        for (ItemPolicy item : policy.itemPolicies()) {
            ItemEvaluation evaluation = byItem.get(item.itemCode());
            String automation = evaluation == null
                    ? "-"
                    : percent(evaluation.evaluation().automationRate());
            out.append(left(item.itemCode(), 10))
                    .append(right(String.valueOf(item.overall().samples()), 8))
                    .append(right(percent(item.overall().observedRate()), 12))
                    .append(right(item.alwaysReview() ? "전건 검수" : "%.3f".formatted(item.confidenceThreshold()), 12))
                    .append(right(automation, 14))
                    .append("  ").append(item.basis()).append('\n');
        }
        out.append(RULE).append('\n');
        return out.toString();
    }

    public String renderVersions(List<PromptVersionOutcome> outcomes) {
        StringBuilder out = new StringBuilder();
        out.append("프롬프트 버전 비교 (각 버전을 따로 보정해 같은 안전선에서 견줌)\n");
        out.append(RULE).append('\n');
        out.append(left("버전", 10)).append(right("표본", 8)).append(right("불일치율", 12))
                .append(right("자동 확정", 14)).append(right("오판 통과율", 16))
                .append(right("보정된 항목", 16)).append('\n');
        for (PromptVersionOutcome outcome : outcomes) {
            out.append(left(outcome.promptVersion(), 10))
                    .append(right(String.valueOf(outcome.overall().samples()), 8))
                    .append(right(percent(outcome.overall().observedRate()), 12))
                    .append(right(percent(outcome.evaluation().automationRate()), 14))
                    .append(right(percent(outcome.evaluation().escapeRate()), 16))
                    .append(right(outcome.calibratedItems() + "/"
                            + (outcome.calibratedItems() + outcome.alwaysReviewItems()), 16))
                    .append('\n');
        }
        out.append(RULE).append('\n');
        return out.toString();
    }

    private String row(String label, PolicyEvaluation evaluation) {
        return left(label, 18)
                + right("%,d (%s)".formatted(evaluation.autoConfirmed(), percent(evaluation.automationRate())), 18)
                + right("%,d".formatted(evaluation.routedToReview()), 14)
                + right(String.valueOf(evaluation.escapedErrors()), 14)
                + right(percent(evaluation.escapeRate()), 16)
                + "\n";
    }

    private String percent(double ratio) {
        return "%.2f%%".formatted(ratio * 100);
    }
}
