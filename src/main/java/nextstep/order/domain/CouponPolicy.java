package nextstep.order.domain;

import nextstep.member.domain.Grade;

/** 쿠폰이 주문 금액에 적용되는 규칙. 쿠폰 종류마다 구현체를 하나씩 둔다. */
public interface CouponPolicy {

    OrderPricing apply(OrderPricing pricing, Grade grade);
}
