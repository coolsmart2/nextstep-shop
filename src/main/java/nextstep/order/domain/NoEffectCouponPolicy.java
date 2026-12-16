package nextstep.order.domain;

import nextstep.member.domain.Grade;

/** 알 수 없는 쿠폰 종류: 금액을 바꾸지 않는다. */
public record NoEffectCouponPolicy() implements CouponPolicy {

    @Override
    public OrderPricing apply(OrderPricing pricing, Grade grade) {
        return pricing;
    }
}
