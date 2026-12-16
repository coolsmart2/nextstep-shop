package nextstep.order.domain;

import nextstep.common.domain.BusinessRuleException;
import nextstep.coupon.domain.Coupon;
import nextstep.member.domain.Grade;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CouponPolicyTest {

    private final CouponPolicyFactory factory = CouponPolicyFactory.standard();

    @Test
    void 정액_쿠폰은_금액에서_할인_금액을_뺀다() {
        OrderPricing pricing = new OrderPricing(60_000, 57_000, false);

        OrderPricing result = factory.create(new Coupon("WELCOME", 1, 3_000, 0)).apply(pricing, Grade.GOLD);

        assertThat(result.total()).isEqualTo(54_000);
        assertThat(result.freeShipping()).isFalse();
    }

    @Test
    void 정률_쿠폰은_할인율만큼_빼고_소수점은_버린다() {
        OrderPricing pricing = new OrderPricing(1_005, 1_005, false);

        OrderPricing result = factory.create(new Coupon("TEN", 2, 0, 10)).apply(pricing, Grade.NORMAL);

        // 1,005 - (10,050 / 100 = 100) = 905
        assertThat(result.total()).isEqualTo(905);
    }

    @Test
    void 무료_배송_쿠폰은_할인_전_금액이_1만원_이상이면_배송비를_면제한다() {
        OrderPricing pricing = new OrderPricing(10_000, 10_000, false);

        OrderPricing result = factory.create(new Coupon("FREESHIP", 3, 0, 0)).apply(pricing, Grade.NORMAL);

        assertThat(result.freeShipping()).isTrue();
        assertThat(result.total()).isEqualTo(10_000);
    }

    @Test
    void 무료_배송_쿠폰은_등급_할인_후_1만원_미만이어도_원금이_1만원_이상이면_배송비를_면제한다() {
        OrderPricing pricing = new OrderPricing(10_000, 9_500, false);

        OrderPricing result = factory.create(new Coupon("FREESHIP", 3, 0, 0)).apply(pricing, Grade.GOLD);

        assertThat(result.freeShipping()).isTrue();
        assertThat(result.total()).isEqualTo(9_500);
    }

    @Test
    void 무료_배송_쿠폰은_할인_전_금액이_1만원_미만이면_면제하지_않는다() {
        OrderPricing pricing = new OrderPricing(9_999, 9_999, false);

        OrderPricing result = factory.create(new Coupon("FREESHIP", 3, 0, 0)).apply(pricing, Grade.NORMAL);

        assertThat(result.freeShipping()).isFalse();
    }

    @Test
    void VIP_회원은_무료_배송_쿠폰을_쓸_수_없다() {
        OrderPricing pricing = new OrderPricing(10_000, 10_000, false);
        CouponPolicy policy = factory.create(new Coupon("FREESHIP", 3, 0, 0));

        assertThatThrownBy(() -> policy.apply(pricing, Grade.VIP))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("VIP 회원은 무료 배송 쿠폰을 사용할 수 없습니다.");
    }

    @Test
    void 알_수_없는_쿠폰_종류는_금액을_바꾸지_않는다() {
        OrderPricing pricing = new OrderPricing(10_000, 10_000, false);

        OrderPricing result = factory.create(new Coupon("ETC", 9, 0, 0)).apply(pricing, Grade.NORMAL);

        assertThat(result).isEqualTo(pricing);
    }

    @Test
    void 쿠폰이_없으면_NullPointerException이_난다() {
        assertThatThrownBy(() -> factory.create(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void 새_쿠폰_종류를_맵으로_등록해_확장할_수_있다() {
        CouponPolicyFactory custom = new CouponPolicyFactory(Map.of(
                99, coupon -> (pricing, grade) -> pricing.discount(5_000)
        ));
        OrderPricing pricing = new OrderPricing(20_000, 20_000, false);

        OrderPricing result = custom.create(new Coupon("SPECIAL", 99, 0, 0)).apply(pricing, Grade.NORMAL);

        assertThat(result.total()).isEqualTo(15_000);
    }
}
