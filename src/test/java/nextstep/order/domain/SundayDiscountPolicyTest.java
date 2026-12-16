package nextstep.order.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class SundayDiscountPolicyTest {

    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 13);
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    private final SundayDiscountPolicy policy = SundayDiscountPolicy.standard();

    @Test
    void 일요일에는_1000원을_할인한다() {
        OrderPricing pricing = new OrderPricing(10_000, 13_000, false);

        assertThat(policy.apply(pricing, SUNDAY).total()).isEqualTo(12_000);
    }

    @Test
    void 일요일이_아니면_할인하지_않는다() {
        OrderPricing pricing = new OrderPricing(10_000, 13_000, false);

        assertThat(policy.apply(pricing, MONDAY).total()).isEqualTo(13_000);
    }

    @Test
    void 일요일_할인_금액이_현재_금액보다_크면_음수가_된다() {
        OrderPricing pricing = new OrderPricing(500, 500, true);

        assertThat(policy.apply(pricing, SUNDAY).total()).isEqualTo(-500);
    }

    @Test
    void 할인_금액은_생성자로_바꿀_수_있다() {
        SundayDiscountPolicy custom = new SundayDiscountPolicy(2_000);
        OrderPricing pricing = new OrderPricing(10_000, 10_000, true);

        assertThat(custom.apply(pricing, SUNDAY).total()).isEqualTo(8_000);
    }
}
