package nextstep.order.domain;

import nextstep.member.domain.Grade;

/**
 * 배송비 정책. 할인 후 금액이 기준 금액 미만이고, VIP가 아니며, 무료 배송이 아니면 배송비를 더한다.
 */
public record ShippingFeePolicy(int freeShippingThreshold, int fee) {

    /** 기본 정책: 5만원 미만이면 배송비 3,000원. */
    public static ShippingFeePolicy standard() {
        return new ShippingFeePolicy(50_000, 3_000);
    }

    public OrderPricing apply(OrderPricing pricing, Grade grade) {
        if (pricing.total() < freeShippingThreshold && !grade.isVip() && !pricing.freeShipping()) {
            return pricing.addFee(fee);
        }
        return pricing;
    }
}
