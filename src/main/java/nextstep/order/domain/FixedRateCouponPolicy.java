package nextstep.order.domain;

import nextstep.member.domain.Grade;

/** 정률 쿠폰: 결제 금액의 할인율만큼 뺀다. 할인액은 정수 나눗셈으로 버린다. */
public record FixedRateCouponPolicy(int rate) implements CouponPolicy {

    @Override
    public OrderPricing apply(OrderPricing pricing, Grade grade) {
        int total = pricing.total();
        return pricing.withTotal(total - total * rate / 100);
    }
}
