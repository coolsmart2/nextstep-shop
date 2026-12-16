package nextstep.order.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;

/** 일요일 할인 정책. 주문 날짜가 일요일이면 할인 금액을 뺀다. */
public record SundayDiscountPolicy(int discountAmount) {

    /** 기본 정책: 일요일 1,000원 할인. */
    public static SundayDiscountPolicy standard() {
        return new SundayDiscountPolicy(1_000);
    }

    public OrderPricing apply(OrderPricing pricing, LocalDate orderDate) {
        if (orderDate.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return pricing.discount(discountAmount);
        }
        return pricing;
    }
}
