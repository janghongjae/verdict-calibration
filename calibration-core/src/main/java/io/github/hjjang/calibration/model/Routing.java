package io.github.hjjang.calibration.model;

/**
 * 판정 한 건을 어디로 보낼지와 그 근거.
 *
 * <p>근거를 함께 남기는 이유는, 나중에 "왜 이건 사람을 안 거쳤나"를 되짚을 수 있어야 하기 때문이다.
 *
 * @author hjjang
 */
public record Routing(Destination destination, String reason) {

    public static Routing autoConfirm(String reason) {
        return new Routing(Destination.AUTO_CONFIRM, reason);
    }

    public static Routing toReviewer(String reason) {
        return new Routing(Destination.REVIEWER, reason);
    }

    public boolean autoConfirmed() {
        return destination == Destination.AUTO_CONFIRM;
    }
}
