package nextstep.order.domain;

/**
 * 주문 금액 계산 중간 결과. 불변 값 객체다.
 * originalTotal: 할인 전 상품 금액 합계, total: 현재까지 계산된 결제 금액,
 * freeShipping: 무료 배송 쿠폰으로 배송비가 면제됐는지 여부
 */
public record OrderPricing(int originalTotal, int total, boolean freeShipping) {

    public OrderPricing withTotal(int total) {
        return new OrderPricing(originalTotal, total, freeShipping);
    }

    public OrderPricing withFreeShipping(boolean freeShipping) {
        return new OrderPricing(originalTotal, total, freeShipping);
    }
}
