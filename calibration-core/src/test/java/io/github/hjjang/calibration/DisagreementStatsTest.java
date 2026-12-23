package io.github.hjjang.calibration;

import io.github.hjjang.calibration.measure.DisagreementStats;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/**
 * 표본이 적을 때 낙관하지 않는지.
 *
 * @author hjjang
 */
class DisagreementStatsTest {

    @Test
    @DisplayName("불일치가 0건이어도 표본이 적으면 상한은 0으로 떨어지지 않는다")
    void zeroDisagreementStillCarriesUncertainty() {
        DisagreementStats small = new DisagreementStats(20, 0);

        assertThat(small.observedRate()).isZero();
        assertThat(small.upperBound()).isGreaterThan(0.10);
    }

    @Test
    @DisplayName("같은 관측 비율이면 표본이 많을수록 상한이 좁아진다")
    void moreSamplesTightenTheBound() {
        DisagreementStats few = new DisagreementStats(20, 0);
        DisagreementStats many = new DisagreementStats(2_000, 0);

        assertThat(many.upperBound()).isLessThan(few.upperBound());
        assertThat(many.upperBound()).isLessThan(0.01);
    }

    @Test
    @DisplayName("상한은 관측 비율보다 항상 크거나 같다")
    void boundNeverUndercutsObservation() {
        DisagreementStats stats = new DisagreementStats(100, 7);

        assertThat(stats.observedRate()).isEqualTo(0.07);
        assertThat(stats.upperBound()).isGreaterThan(stats.observedRate());
        assertThat(stats.agreementRate()).isCloseTo(0.93, within(1e-9));
    }

    @Test
    @DisplayName("표본이 없으면 아무것도 보장할 수 없으므로 상한은 1이다")
    void noSampleMeansNoGuarantee() {
        assertThat(DisagreementStats.empty().upperBound()).isEqualTo(1.0);
    }

    @Test
    @DisplayName("불일치 수가 표본 수를 넘을 수 없다")
    void rejectsImpossibleCounts() {
        assertThatThrownBy(() -> new DisagreementStats(5, 6))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
