package io.github.hjjang.calibration.model;

/**
 * 자동 판정 한 건과, 그에 대해 사람이 내린 최종 판정.
 *
 * <p>보정의 재료다. 최종 판정이 없는 기록은 아직 대조할 수 없으므로 측정에서 빠진다.
 *
 * @param itemCode      보정 단위. 항목마다 난이도가 달라 임계값을 따로 잡는다
 * @param subjectId     판정 대상
 * @param promptVersion 이 판정을 만들어 낸 프롬프트 버전
 * @param autoVerdict   자동 판정
 * @param confidence    자동 판정의 확신도 (0.0 ~ 1.0)
 * @param finalVerdict  사람이 확정한 판정. 아직 없으면 {@code null}
 *
 * @author hjjang
 */
public record JudgmentRecord(
        String itemCode,
        String subjectId,
        String promptVersion,
        Verdict autoVerdict,
        double confidence,
        Verdict finalVerdict) {

    public JudgmentRecord {
        if (itemCode == null || itemCode.isEmpty()) {
            throw new IllegalArgumentException("[calibration] 항목 코드가 비어 있습니다.");
        }
        if (autoVerdict == null) {
            throw new IllegalArgumentException("[calibration] 자동 판정이 비어 있습니다.");
        }
        if (confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException("[calibration] 확신도는 0과 1 사이여야 합니다: " + confidence);
        }
    }

    /** 사람의 최종 판정과 대조할 수 있는 기록인지. */
    public boolean isComparable() {
        return finalVerdict != null;
    }

    /** 자동 판정이 최종 판정과 어긋났는지. */
    public boolean disagrees() {
        return isComparable() && autoVerdict != finalVerdict;
    }
}
