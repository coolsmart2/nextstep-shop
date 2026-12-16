package nextstep.order.application;

import lombok.RequiredArgsConstructor;
import nextstep.coupon.domain.Coupon;
import nextstep.common.domain.BusinessRuleException;
import nextstep.coupon.infra.CouponRepository;
import nextstep.member.domain.Member;
import nextstep.member.infra.MemberRepository;
import nextstep.product.domain.Product;
import nextstep.product.infra.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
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

    public int order(Long memberId, List<Long> productIds, List<Integer> quantities, String couponCode) {
        Member member = memberRepository.findById(memberId).orElseThrow();
        int originalTotal = calculateOriginalTotal(productIds, quantities);
        int total = applyGradeDiscount(member, originalTotal);
        boolean freeShipping = false;

        if (couponCode != null) {
            Coupon c = couponRepository.findByCode(couponCode);
            if (c.getType() == 1) total -= c.getAmount();
            else if (c.getType() == 2) total = total - total * c.getRate() / 100;
            else if (c.getType() == 3) {
                if (member.getGrade().name().equals("VIP")) throw new BusinessRuleException("VIP 회원은 무료 배송 쿠폰을 사용할 수 없습니다.");
                freeShipping = originalTotal >= 10000;
            }
        }
        total = applyShippingFee(member, total, freeShipping);
        total = applySundayDiscount(total);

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
            if (p.getStock() < quantities.get(i)) throw new RuntimeException("재고 부족");
            total += p.getPrice() * quantities.get(i);
        }
        return total;
    }

    private int applyGradeDiscount(Member member, int total) {
        if (member.getGrade().name().equals("VIP")) return (int) (total * 0.9);
        if (member.getGrade().name().equals("GOLD")) return (int) (total * 0.95);
        return total;
    }

    private int applyShippingFee(Member member, int total, boolean freeShipping) {
        if (total < 50000 && !member.getGrade().name().equals("VIP") && !freeShipping) return total + 3000;
        return total;
    }

    private int applySundayDiscount(int total) {
        if (LocalDate.now(clock).getDayOfWeek() == DayOfWeek.SUNDAY) return total - 1000;
        return total;
    }

    private void decreaseStocks(List<Long> productIds, List<Integer> quantities) {
        for (int i = 0; i < productIds.size(); i++) {
            Product p = productRepository.findById(productIds.get(i));
            p.setStock(p.getStock() - quantities.get(i));
        }
    }
}
