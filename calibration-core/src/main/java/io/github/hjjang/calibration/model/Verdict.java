package io.github.hjjang.calibration.model;

/**
 * 한 항목에 대한 판정값.
 *
 * @author hjjang
 */
public enum Verdict {

    /** 기준을 만족함. */
    PASS,

    /** 기준을 만족하지 못함. */
    FAIL,

    /** 자동으로는 결론을 내지 못함. 보정 대상이 아니라 언제나 사람에게 간다. */
    INCONCLUSIVE
}
