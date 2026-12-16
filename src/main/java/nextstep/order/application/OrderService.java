package nextstep.order.application;

import lombok.RequiredArgsConstructor;
import nextstep.coupon.infra.CouponRepository;
import nextstep.member.domain.Member;
import nextstep.member.infra.MemberRepository;
import nextstep.order.domain.CouponPolicy;
import nextstep.order.domain.CouponPolicyFactory;
import nextstep.order.domain.NoEffectCouponPolicy;
import nextstep.order.domain.Order;
import nextstep.order.domain.OrderLine;
import nextstep.order.domain.OrderLines;
import nextstep.product.domain.Product;
import nextstep.product.infra.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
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
    private final CouponPolicyFactory couponPolicyFactory = CouponPolicyFactory.standard();

    public int order(Long memberId, List<Long> productIds, List<Integer> quantities, String couponCode) {
        Member member = memberRepository.findById(memberId).orElseThrow();
        OrderLines orderLines = loadOrderLines(productIds, quantities);
        orderLines.checkStocks();
        CouponPolicy couponPolicy = resolveCouponPolicy(couponCode);

        Order order = new Order(member.getGrade(), orderLines, couponPolicy);
        int total = order.calculateTotal(LocalDate.now(clock));

        paymentGateway.pay(member.getCardNo(), total);
        order.complete();
        notificationGateway.send(member.getEmail(), "주문 완료: " + total);
        return total;
    }

    private OrderLines loadOrderLines(List<Long> productIds, List<Integer> quantities) {
        List<OrderLine> lines = new ArrayList<>(productIds.size());
        for (int i = 0; i < productIds.size(); i++) {
            Product product = productRepository.findById(productIds.get(i));
            lines.add(new OrderLine(product, quantities.get(i)));
        }
        return new OrderLines(lines);
    }

    private CouponPolicy resolveCouponPolicy(String couponCode) {
        if (couponCode == null) {
            return new NoEffectCouponPolicy();
        }
        return couponPolicyFactory.create(couponRepository.findByCode(couponCode));
    }
}
