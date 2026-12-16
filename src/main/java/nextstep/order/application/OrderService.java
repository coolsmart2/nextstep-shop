package nextstep.order.application;

import lombok.RequiredArgsConstructor;
import nextstep.coupon.infra.CouponRepository;
import nextstep.member.domain.Member;
import nextstep.member.infra.MemberRepository;
import nextstep.order.domain.CouponPolicyFactory;
import nextstep.order.domain.OrderPricing;
import nextstep.order.domain.ShippingFeePolicy;
import nextstep.order.domain.SundayDiscountPolicy;
import nextstep.product.domain.Product;
import nextstep.product.infra.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class OrderService {

    private final MemberRepository memberRepository;
    private final ProductRepository productRepository;
    private final CouponRepository couponRepository;
    private final Clock clock;
    private final PaymentGateway paymentGateway;
    private final NotificationGateway notificationGateway;
    private final ShippingFeePolicy shippingFeePolicy = ShippingFeePolicy.standard();
    private final SundayDiscountPolicy sundayDiscountPolicy = SundayDiscountPolicy.standard();

    public int order(Long memberId, List<Long> productIds, List<Integer> quantities, String couponCode) {
        Member member = memberRepository.findById(memberId).orElseThrow();
        int originalTotal = calculateOriginalTotal(productIds, quantities);
        OrderPricing pricing = new OrderPricing(originalTotal, applyGradeDiscount(member, originalTotal), false);

        if (couponCode != null) {
            pricing = CouponPolicyFactory.from(couponRepository.findByCode(couponCode)).apply(pricing, member.getGrade());
        }
        pricing = shippingFeePolicy.apply(pricing, member.getGrade());
        pricing = sundayDiscountPolicy.apply(pricing, LocalDate.now(clock));
        int total = pricing.total();

        paymentGateway.pay(member.getCardNo(), total);
        decreaseStocks(productIds, quantities);
        notificationGateway.send(member.getEmail(), "주문 완료: " + total);
        return total;
    }

    /** 재고를 확인하면서 할인 전 상품 금액 합계를 구한다. 재고가 부족하면 예외를 던진다. */
    private int calculateOriginalTotal(List<Long> productIds, List<Integer> quantities) {
        int total = 0;
        for (int i = 0; i < productIds.size(); i++) {
            Product p = productRepository.findById(productIds.get(i));
            p.checkStock(quantities.get(i));
            total += p.calculatePrice(quantities.get(i));
        }
        return total;
    }

    private int applyGradeDiscount(Member member, int total) {
        return member.applyGradeDiscount(total);
    }

    private void decreaseStocks(List<Long> productIds, List<Integer> quantities) {
        for (int i = 0; i < productIds.size(); i++) {
            Product p = productRepository.findById(productIds.get(i));
            p.decreaseStock(quantities.get(i));
        }
    }
}
