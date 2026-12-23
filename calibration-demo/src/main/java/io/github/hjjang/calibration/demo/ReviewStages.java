package io.github.hjjang.calibration.demo;

import io.github.hjjang.calibration.model.JudgmentRecord;
import io.github.hjjang.calibration.model.Routing;
import io.github.hjjang.calibration.pipeline.Stage;
import io.github.hjjang.calibration.pipeline.StageOutcome;
import io.github.hjjang.calibration.policy.CalibrationPolicy;

import java.util.Map;

/**
 * 검토 공정을 이루는 단계들.
 *
 * <p>각 단계가 단독으로 완결되므로, 멈춘 자리가 곧 사람이 이어받을 자리가 된다.
 *
 * @author hjjang
 */
final class ReviewStages {

    private ReviewStages() {
    }

    /** 이미 처리된 건을 걸러 같은 대상을 두 번 판정하지 않게 한다. */
    static Stage<ReviewSubject> dropAlreadyHandled() {
        return stage("중복차단", subject -> subject.alreadyHandled()
                ? StageOutcome.drop(subject, "이미 처리된 건")
                : StageOutcome.proceed(subject));
    }

    /** 미리 만들어 둔 판정을 붙인다. 판정이 없는 대상은 예외로 드러난다. */
    static Stage<ReviewSubject> attachJudgment(Map<String, JudgmentRecord> judgments) {
        return stage("자동판정", subject -> {
            JudgmentRecord judgment = judgments.get(subject.subjectId());
            if (judgment == null) {
                throw new IllegalStateException("판정 결과를 찾지 못함: " + subject.subjectId());
            }
            return StageOutcome.proceed(subject.judged(judgment));
        });
    }

    /** 보정 정책으로 자동 확정과 검수를 가른다. */
    static Stage<ReviewSubject> applyGate(CalibrationPolicy policy) {
        return stage("보정게이트", subject -> {
            Routing routing = policy.route(subject.judgment());
            return routing.autoConfirmed()
                    ? StageOutcome.proceed(subject)
                    : StageOutcome.park(subject, routing.reason());
        });
    }

    static Stage<ReviewSubject> release() {
        return stage("출고", StageOutcome::proceed);
    }

    private static Stage<ReviewSubject> stage(String name, Body body) {
        return new Stage<>() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public StageOutcome<ReviewSubject> apply(ReviewSubject subject) throws Exception {
                return body.apply(subject);
            }
        };
    }

    @FunctionalInterface
    private interface Body {
        StageOutcome<ReviewSubject> apply(ReviewSubject subject) throws Exception;
    }
}
