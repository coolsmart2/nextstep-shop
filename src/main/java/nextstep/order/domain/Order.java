package nextstep.order.domain;

import nextstep.member.domain.Grade;

import java.time.LocalDate;

/** 주문 도메인 객체. 금액 계산(조회)과 결제 완료 후 재고 차감(명령)을 분리한다. */
public final class Order {

    private final Grade grade;
    private final OrderLines orderLines;
    private final OrderPricingPolicies policies;

    public Order(Grade grade, OrderLines orderLines, CouponPolicy couponPolicy) {
        this(grade, orderLines, new OrderPricingPolicies(couponPolicy));
    }

    public Order(Grade grade, OrderLines orderLines, OrderPricingPolicies policies) {
        this.grade = grade;
        this.orderLines = orderLines;
        this.policies = policies;
    }

    /** 등급 할인 → 쿠폰 → 배송비 → 일요일 할인 순서로 최종 결제 금액을 계산한다. */
    public int calculateTotal(LocalDate orderDate) {
        int originalTotal = orderLines.originalTotal();
        OrderPricing pricing = new OrderPricing(originalTotal, grade.applyDiscount(originalTotal), false);
        OrderPricing priced = policies.apply(pricing, grade, orderDate);
        return priced.total();
    }

    /** 결제가 끝난 뒤 주문 항목의 재고를 차감한다. */
    public void complete() {
        orderLines.decreaseStocks();
    }
}
