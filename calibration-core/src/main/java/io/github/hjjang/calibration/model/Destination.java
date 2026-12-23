package io.github.hjjang.calibration.model;

/**
 * 자동 판정을 어디로 보낼지.
 *
 * @author hjjang
 */
public enum Destination {

    /** 사람을 거치지 않고 그대로 확정한다. */
    AUTO_CONFIRM,

    /** 검수자에게 넘긴다. */
    REVIEWER
}
