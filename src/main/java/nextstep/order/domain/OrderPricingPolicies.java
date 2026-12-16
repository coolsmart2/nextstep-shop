package nextstep.order.domain;

import nextstep.member.domain.Grade;

import java.time.LocalDate;

/** 쿠폰, 배송비, 일요일 할인을 이어서 적용하는 가격 정책. */
public final class OrderPricingPolicies {

    private final CouponPolicy couponPolicy;
    private final ShippingFeePolicy shippingFeePolicy;
    private final SundayDiscountPolicy sundayDiscountPolicy;

    public OrderPricingPolicies(CouponPolicy couponPolicy) {
        this(couponPolicy, new ShippingFeePolicy(), new SundayDiscountPolicy());
    }

    public OrderPricingPolicies(
            CouponPolicy couponPolicy,
            ShippingFeePolicy shippingFeePolicy,
            SundayDiscountPolicy sundayDiscountPolicy
    ) {
        this.couponPolicy = couponPolicy;
        this.shippingFeePolicy = shippingFeePolicy;
        this.sundayDiscountPolicy = sundayDiscountPolicy;
    }

    public OrderPricing apply(OrderPricing pricing, Grade grade, LocalDate orderDate) {
        OrderPricing discounted = couponPolicy.apply(pricing, grade);
        OrderPricing withFee = shippingFeePolicy.apply(discounted, grade);
        return sundayDiscountPolicy.apply(withFee, orderDate);
    }
}
