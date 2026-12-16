package nextstep.order.domain;

import nextstep.member.domain.Grade;
import nextstep.member.domain.Member;
import nextstep.product.domain.Product;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 13);

    @Test
    void 일반_회원_평일_쿠폰_없음_주문_금액을_계산한다() {
        Member member = Member.join("철수");
        OrderLines lines = new OrderLines(List.of(new OrderLine(new Product("키보드", 30_000, 10), 1)));
        Order order = new Order(member, lines, new NoEffectCouponPolicy());

        assertThat(order.calculateTotal(MONDAY)).isEqualTo(33_000);
    }

    @Test
    void VIP_회원_정률_쿠폰_일요일_할인이_순서대로_적용된다() {
        Member member = Member.join("영희");
        member.changeGrade(Grade.VIP);
        OrderLines lines = new OrderLines(List.of(new OrderLine(new Product("키보드", 100_000, 10), 1)));
        Order order = new Order(member, lines, new FixedRateCouponPolicy(10));

        // 100_000 -> VIP 10% = 90_000 -> 정률 10% -9_000 = 81_000 -> VIP 무료배송 -> 일요일 -1_000 = 80_000
        assertThat(order.calculateTotal(SUNDAY)).isEqualTo(80_000);
    }

    @Test
    void 무료_배송_쿠폰이면_5만원_미만이어도_배송비가_없다() {
        Member member = Member.join("철수");
        OrderLines lines = new OrderLines(List.of(new OrderLine(new Product("마우스", 20_000, 10), 1)));
        Order order = new Order(member, lines, new FreeShippingCouponPolicy());

        assertThat(order.calculateTotal(MONDAY)).isEqualTo(20_000);
    }

    @Test
    void 금액_계산은_재고를_차감하지_않고_complete_호출_시_재고를_차감한다() {
        Member member = Member.join("철수");
        Product product = new Product("키보드", 30_000, 10);
        Order order = new Order(member, new OrderLines(List.of(new OrderLine(product, 3))), new NoEffectCouponPolicy());

        order.calculateTotal(MONDAY);
        assertThat(product.getStock()).isEqualTo(10);

        order.complete();
        assertThat(product.getStock()).isEqualTo(7);
    }
}
