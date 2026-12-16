package nextstep.order.domain;

import nextstep.common.domain.BusinessRuleException;
import nextstep.member.domain.Grade;

/** 무료 배송 쿠폰: 할인 전 금액이 1만원 이상이면 배송비를 면제한다. VIP는 사용할 수 없다. */
public record FreeShippingCouponPolicy() implements CouponPolicy {

    @Override
    public OrderPricing apply(OrderPricing pricing, Grade grade) {
        if (grade.isVip()) {
            throw new BusinessRuleException("VIP 회원은 무료 배송 쿠폰을 사용할 수 없습니다.");
        }
        if (pricing.originalTotal() >= 10_000) {
            return pricing.markFreeShipping();
        }
        return pricing;
    }
}
