package nextstep.member.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GradeTest {

    @Test
    void 일반_등급은_금액을_할인하지_않는다() {
        assertThat(Grade.NORMAL.applyDiscount(10_000)).isEqualTo(10_000);
    }

    @Test
    void 골드_등급은_5퍼센트를_할인한다() {
        assertThat(Grade.GOLD.applyDiscount(60_000)).isEqualTo(57_000);
    }

    @Test
    void 골드_등급의_할인_금액은_정수로_내림한다() {
        // 10,001 × 0.95 = 9,500.95 → 9,500
        assertThat(Grade.GOLD.applyDiscount(10_001)).isEqualTo(9_500);
    }

    @Test
    void VIP_등급은_10퍼센트를_할인한다() {
        assertThat(Grade.VIP.applyDiscount(60_000)).isEqualTo(54_000);
    }

    @Test
    void VIP_등급의_할인_금액은_정수로_내림한다() {
        // 10,001 × 0.9 = 9,000.9 → 9,000
        assertThat(Grade.VIP.applyDiscount(10_001)).isEqualTo(9_000);
    }

    @Test
    void VIP_등급만_VIP다() {
        assertThat(Grade.VIP.isVip()).isTrue();
        assertThat(Grade.GOLD.isVip()).isFalse();
        assertThat(Grade.NORMAL.isVip()).isFalse();
    }
}
