package io.github.hjjang.calibration.pipeline;

/**
 * 단독으로 완결되는 처리 단계.
 *
 * <p>공정을 한 덩어리로 자동화하면 오류가 어느 지점에서 났는지 드러나지 않는다.
 * 단계를 쪼개 두면 멈춘 자리가 바로 보이고, 기능을 더할 때도 그 단계만 고치면 되어 변경이 전체로 번지지 않는다.
 *
 * @author hjjang
 */
public interface Stage<T> {

    /** 기록과 집계에 쓰이는 단계 이름. */
    String name();

    StageOutcome<T> apply(T subject) throws Exception;
}
