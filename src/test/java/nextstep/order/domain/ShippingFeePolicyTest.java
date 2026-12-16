package nextstep.order.domain;

import nextstep.member.domain.Grade;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ShippingFeePolicyTest {

    private final ShippingFeePolicy policy = ShippingFeePolicy.standard();

    @Test
    void 할인_후_금액이_5만원_미만이면_배송비_3000원을_더한다() {
        OrderPricing pricing = new OrderPricing(10_000, 10_000, false);

        assertThat(policy.apply(pricing, Grade.NORMAL).total()).isEqualTo(13_000);
    }

    @Test
    void 할인_후_금액이_49999원이면_배송비를_더한다() {
        OrderPricing pricing = new OrderPricing(49_999, 49_999, false);

        assertThat(policy.apply(pricing, Grade.NORMAL).total()).isEqualTo(52_999);
    }

    @Test
    void 할인_후_금액이_5만원이면_배송비가_없다() {
        OrderPricing pricing = new OrderPricing(50_000, 50_000, false);

        assertThat(policy.apply(pricing, Grade.NORMAL).total()).isEqualTo(50_000);
    }

    @Test
    void 할인_후_금액이_5만원_이상이면_배송비가_없다() {
        // 원금 60,000 → 골드 할인 후 57,000. 기준은 할인 후 금액이다
        OrderPricing pricing = new OrderPricing(60_000, 57_000, false);

        assertThat(policy.apply(pricing, Grade.GOLD).total()).isEqualTo(57_000);
    }

    @Test
    void 기준_금액과_배송비는_생성자로_바꿀_수_있다() {
        ShippingFeePolicy custom = new ShippingFeePolicy(10_000, 2_000);
        OrderPricing pricing = new OrderPricing(9_999, 9_999, false);

        assertThat(custom.apply(pricing, Grade.NORMAL).total()).isEqualTo(11_999);
    }

    @Test
    void 원금이_5만원이어도_할인_후_5만원_미만이면_배송비를_더한다() {
        // 원금 50,000 → 골드 할인 후 47,500 → 배송비 포함 50,500
        OrderPricing pricing = new OrderPricing(50_000, 47_500, false);

        assertThat(policy.apply(pricing, Grade.GOLD).total()).isEqualTo(50_500);
    }

    @Test
    void VIP_회원은_배송비를_내지_않는다() {
        OrderPricing pricing = new OrderPricing(10_000, 9_000, false);

        assertThat(policy.apply(pricing, Grade.VIP).total()).isEqualTo(9_000);
    }

    @Test
    void 무료_배송이_표시된_주문은_배송비를_내지_않는다() {
        OrderPricing pricing = new OrderPricing(10_000, 10_000, true);

        assertThat(policy.apply(pricing, Grade.NORMAL).total()).isEqualTo(10_000);
    }
}
