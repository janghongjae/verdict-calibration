package io.github.hjjang.calibration.pipeline;

/**
 * 한 단계를 지난 대상의 거취.
 *
 * @author hjjang
 */
public enum Disposition {

    /** 다음 단계로 넘긴다. */
    PROCEED,

    /** 사람이 이어받도록 빼 둔다. 라인은 멈추지 않는다. */
    PARK,

    /** 더 볼 필요가 없어 흐름에서 제외한다. */
    DROP
}
