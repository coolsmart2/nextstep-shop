package nextstep.order.domain;

import nextstep.member.domain.Grade;

/** 정액 쿠폰: 결제 금액에서 할인 금액을 뺀다. */
public record FixedAmountCouponPolicy(int amount) implements CouponPolicy {

    @Override
    public OrderPricing apply(OrderPricing pricing, Grade grade) {
        return pricing.withTotal(pricing.total() - amount);
    }
}
