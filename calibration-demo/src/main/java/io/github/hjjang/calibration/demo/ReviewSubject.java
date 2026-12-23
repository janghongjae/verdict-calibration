package io.github.hjjang.calibration.demo;

import io.github.hjjang.calibration.model.JudgmentRecord;

/**
 * 공정을 타고 흐르는 대상 한 건.
 *
 * @author hjjang
 */
record ReviewSubject(String subjectId, String itemCode, boolean alreadyHandled, JudgmentRecord judgment) {

    static ReviewSubject pending(String subjectId, String itemCode, boolean alreadyHandled) {
        return new ReviewSubject(subjectId, itemCode, alreadyHandled, null);
    }

    ReviewSubject judged(JudgmentRecord judgment) {
        return new ReviewSubject(subjectId, itemCode, alreadyHandled, judgment);
    }
}
