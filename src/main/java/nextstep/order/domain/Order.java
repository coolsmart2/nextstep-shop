package nextstep.order.domain;

import nextstep.member.domain.Member;

import java.time.LocalDate;

/** 주문 도메인 객체. 금액 계산(조회)과 결제 완료 후 재고 차감(명령)을 분리한다. */
public final class Order {

    private final Member member;
    private final OrderLines orderLines;
    private final CouponPolicy couponPolicy;
    private final ShippingFeePolicy shippingFeePolicy;
    private final SundayDiscountPolicy sundayDiscountPolicy;

    public Order(Member member, OrderLines orderLines, CouponPolicy couponPolicy) {
        this(member, orderLines, couponPolicy, ShippingFeePolicy.standard(), SundayDiscountPolicy.standard());
    }

    public Order(
            Member member,
            OrderLines orderLines,
            CouponPolicy couponPolicy,
            ShippingFeePolicy shippingFeePolicy,
            SundayDiscountPolicy sundayDiscountPolicy
    ) {
        this.member = member;
        this.orderLines = orderLines;
        this.couponPolicy = couponPolicy;
        this.shippingFeePolicy = shippingFeePolicy;
        this.sundayDiscountPolicy = sundayDiscountPolicy;
    }

    /** 등급 할인 → 쿠폰 → 배송비 → 일요일 할인 순서로 최종 결제 금액을 계산한다. */
    public int calculateTotal(LocalDate orderDate) {
        int originalTotal = orderLines.originalTotal();
        OrderPricing pricing = new OrderPricing(originalTotal, member.applyGradeDiscount(originalTotal), false);
        pricing = couponPolicy.apply(pricing, member.getGrade());
        pricing = shippingFeePolicy.apply(pricing, member.getGrade());
        pricing = sundayDiscountPolicy.apply(pricing, orderDate);
        return pricing.total();
    }

    /** 결제가 끝난 뒤 주문 항목의 재고를 차감한다. */
    public void complete() {
        orderLines.decreaseStocks();
    }
}
