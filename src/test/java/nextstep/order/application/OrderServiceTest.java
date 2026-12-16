package nextstep.order.application;

import nextstep.common.domain.BusinessRuleException;
import nextstep.coupon.domain.Coupon;
import nextstep.fake.FakeCouponRepository;
import nextstep.fake.FakeMemberRepository;
import nextstep.fake.FakeProductRepository;
import nextstep.fake.SpyNotificationGateway;
import nextstep.fake.SpyPaymentGateway;
import nextstep.member.domain.Grade;
import nextstep.member.domain.Member;
import nextstep.product.domain.Product;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;

import static nextstep.fixture.CouponBuilder.aCoupon;
import static nextstep.fixture.MemberBuilder.aMember;
import static nextstep.fixture.ProductBuilder.aProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 레거시 OrderService의 현재 동작을 고정하는 테스트(특성 테스트).
 * 기대값은 리팩터링이 끝날 때까지 고치지 않는다. 고치고 싶어지면 동작이 바뀐 것이다.
 */
class OrderServiceTest {

    private static final LocalDate WEEKDAY = LocalDate.of(2026, 12, 14);  // 월요일
    private static final LocalDate SUNDAY = LocalDate.of(2026, 12, 13);   // 일요일

    private final FakeMemberRepository memberRepository = new FakeMemberRepository();
    private final FakeProductRepository productRepository = new FakeProductRepository();
    private final FakeCouponRepository couponRepository = new FakeCouponRepository();
    private final SpyPaymentGateway paymentGateway = new SpyPaymentGateway();
    private final SpyNotificationGateway notificationGateway = new SpyNotificationGateway();
    private final OrderService orderService = orderServiceOn(WEEKDAY);

    @Test
    void 골드_회원은_상품_금액에서_5퍼센트_할인된_금액을_결제한다() {
        // given
        Member member = memberRepository.save(aMember().grade(Grade.GOLD).build());
        Product product = productRepository.save(aProduct().name("코트").price(60_000).build());

        // when
        int orderMoney = orderService.order(member.getId(), List.of(product.getId()), List.of(1), null);

        // then
        // 60,000 × 0.95 = 57,000. 50,000원 이상이라 배송비 없음
        assertThat(orderMoney).isEqualTo(57_000);
        // 결제·메일 발송은 대역(Spy)으로 기록해 아래 테스트에서 확인한다.
    }

    // ---- 재고 ----

    @Test
    void 재고가_부족하면_재고_부족_예외가_나고_결제와_알림과_재고_차감이_일어나지_않는다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 1);

        assertThatThrownBy(() -> 주문한다(orderService, member, shirt, 2, null))
                .isExactlyInstanceOf(RuntimeException.class)
                .hasMessage("재고 부족");

        assertThat(paymentGateway.payments()).isEmpty();
        assertThat(notificationGateway.notifications()).isEmpty();
        assertThat(재고(shirt)).isEqualTo(1);
    }

    @Test
    void 재고와_같은_수량을_주문하면_재고가_0이_된다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 2);

        int orderMoney = 주문한다(orderService, member, shirt, 2, null);

        assertThat(orderMoney).isEqualTo(23_000);   // 20,000 + 배송비 3,000
        assertThat(재고(shirt)).isEqualTo(0);
    }

    @Test
    void 여러_상품의_금액을_합산하고_각각의_재고를_차감한다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 100);
        Product coat = 상품("코트", 20_000, 5);

        int orderMoney = orderService.order(member.getId(),
                List.of(shirt.getId(), coat.getId()), List.of(2, 1), null);

        assertThat(orderMoney).isEqualTo(43_000);   // 40,000 + 배송비 3,000
        assertThat(재고(shirt)).isEqualTo(98);
        assertThat(재고(coat)).isEqualTo(4);
    }

    @Test
    void 같은_상품을_두_번_담으면_재고_확인은_각각_하고_차감은_누적된다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 5);

        int orderMoney = orderService.order(member.getId(),
                List.of(shirt.getId(), shirt.getId()), List.of(3, 4), null);

        assertThat(orderMoney).isEqualTo(70_000);
        assertThat(재고(shirt)).isEqualTo(-2);   // 5 - 3 - 4. 음수 재고를 막지 않는다
    }

    @Test
    void 여러_상품_중_하나라도_재고가_부족하면_다른_상품의_재고도_차감되지_않는다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 10);
        Product coat = 상품("코트", 20_000, 1);

        assertThatThrownBy(() -> orderService.order(
                member.getId(), List.of(shirt.getId(), coat.getId()), List.of(2, 2), null))
                .isExactlyInstanceOf(RuntimeException.class)
                .hasMessage("재고 부족");

        assertThat(재고(shirt)).isEqualTo(10);
        assertThat(재고(coat)).isEqualTo(1);
        assertThat(paymentGateway.payments()).isEmpty();
        assertThat(notificationGateway.notifications()).isEmpty();
    }

    // ---- 등급 할인 ----

    @Test
    void 일반_회원은_할인_없이_상품_금액에_배송비를_더한다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 100);

        assertThat(주문한다(orderService, member, shirt, 1, null)).isEqualTo(13_000);
    }

    @Test
    void 골드_회원은_10001원에서_5퍼센트를_뺀_금액을_정수로_내림한다() {
        Member member = 회원(Grade.GOLD);
        Product bag = 상품("가방", 10_001, 100);

        // 10,001 × 0.95 = 9,500.95 → 9,500, 배송비 3,000
        assertThat(주문한다(orderService, member, bag, 1, null)).isEqualTo(12_500);
    }

    @Test
    void VIP_회원은_10퍼센트_할인된다() {
        Member vip = 회원(Grade.VIP);
        Product coat = 상품("코트", 60_000, 100);

        assertThat(주문한다(orderService, vip, coat, 1, null)).isEqualTo(54_000);
    }

    @Test
    void VIP_회원은_배송비를_내지_않는다() {
        Member vip = 회원(Grade.VIP);
        Product shirt = 상품("셔츠", 10_000, 100);

        assertThat(주문한다(orderService, vip, shirt, 1, null)).isEqualTo(9_000);   // 배송비 없음
    }

    // ---- 배송비 경계 ----

    @Test
    void 할인_후_금액이_49999원이면_배송비_3000원을_더한다() {
        Member member = 회원(Grade.NORMAL);
        Product jacket = 상품("재킷", 49_999, 100);

        assertThat(주문한다(orderService, member, jacket, 1, null)).isEqualTo(52_999);
    }

    @Test
    void 할인_후_금액이_50000원이면_배송비가_없다() {
        Member member = 회원(Grade.NORMAL);
        Product jacket = 상품("재킷", 50_000, 100);

        assertThat(주문한다(orderService, member, jacket, 1, null)).isEqualTo(50_000);
    }

    @Test
    void 원금이_50000원이어도_등급_할인_후_50000원_미만이면_배송비_3000원을_더한다() {
        Member gold = 회원(Grade.GOLD);
        Product jacket = 상품("재킷", 50_000, 100);

        // 50,000 × 0.95 = 47,500 < 50,000 → 배송비 3,000 = 50,500
        assertThat(주문한다(orderService, gold, jacket, 1, null)).isEqualTo(50_500);
    }

    // ---- 쿠폰 ----

    @Test
    void 정액_쿠폰은_등급_할인_후_금액에서_뺀다() {
        Member gold = 회원(Grade.GOLD);
        Product coat = 상품("코트", 60_000, 100);
        couponRepository.save(aCoupon().code("WELCOME3000").fixedAmount(3_000).build());

        // 60,000 × 0.95 = 57,000 - 3,000 = 54,000, 배송비 없음
        assertThat(주문한다(orderService, gold, coat, 1, "WELCOME3000")).isEqualTo(54_000);
    }

    @Test
    void 정액_쿠폰이_상품_금액보다_크면_음수_금액을_결제한다() {
        Member member = 회원(Grade.NORMAL);
        Product pen = 상품("볼펜", 500, 100);
        couponRepository.save(aCoupon().code("BIG").fixedAmount(5_000).build());

        // 500 - 5,000 = -4,500, 배송비 3,000 → -1,500
        assertThat(주문한다(orderService, member, pen, 1, "BIG")).isEqualTo(-1_500);
        assertThat(paymentGateway.payments())
                .containsExactly(new SpyPaymentGateway.Payment(member.getCardNo(), -1_500));
    }

    @Test
    void 정률_쿠폰은_등급_할인_후_금액에_적용한다() {
        Member vip = 회원(Grade.VIP);
        Product shirt = 상품("셔츠", 10_000, 100);
        couponRepository.save(aCoupon().code("TEN").rate(10).build());

        // 10,000 × 0.9 = 9,000 → 9,000 - 900 = 8,100, VIP라 배송비 없음
        assertThat(주문한다(orderService, vip, shirt, 1, "TEN")).isEqualTo(8_100);
    }

    @Test
    void 정률_쿠폰_할인액은_정수_나눗셈으로_내림한다() {
        Member member = 회원(Grade.NORMAL);
        Product socks = 상품("양말", 1_005, 100);
        couponRepository.save(aCoupon().code("TEN").rate(10).build());

        // 할인액 = 10,050 / 100 = 100 (100.5를 내림) → 905, 배송비 3,000
        assertThat(주문한다(orderService, member, socks, 1, "TEN")).isEqualTo(3_905);
    }

    @Test
    void 무료_배송_쿠폰은_할인_전_금액이_1만원_이상이면_배송비를_면제한다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 100);
        couponRepository.save(aCoupon().code("FREESHIP").freeShipping().build());

        assertThat(주문한다(orderService, member, shirt, 1, "FREESHIP")).isEqualTo(10_000);
    }

    @Test
    void 무료_배송_쿠폰도_할인_전_금액이_1만원_미만이면_배송비를_낸다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 9_999, 100);
        couponRepository.save(aCoupon().code("FREESHIP").freeShipping().build());

        assertThat(주문한다(orderService, member, shirt, 1, "FREESHIP")).isEqualTo(12_999);
    }

    @Test
    void 무료_배송_쿠폰_기준은_등급_할인_전_금액이다() {
        Member gold = 회원(Grade.GOLD);
        Product shirt = 상품("셔츠", 10_000, 100);
        couponRepository.save(aCoupon().code("FREESHIP").freeShipping().build());

        // 할인 전 10,000원이라 면제. 할인 후 9,500원이어도 배송비 없음
        assertThat(주문한다(orderService, gold, shirt, 1, "FREESHIP")).isEqualTo(9_500);
    }

    @Test
    void VIP_회원은_무료_배송_쿠폰을_쓰면_거절되고_아무_처리도_하지_않는다() {
        Member vip = 회원(Grade.VIP);
        Product shirt = 상품("셔츠", 10_000, 100);
        couponRepository.save(aCoupon().code("FREESHIP").freeShipping().build());

        assertThatThrownBy(() -> 주문한다(orderService, vip, shirt, 1, "FREESHIP"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("VIP 회원은 무료 배송 쿠폰을 사용할 수 없습니다.");

        assertThat(paymentGateway.payments()).isEmpty();
        assertThat(notificationGateway.notifications()).isEmpty();
        assertThat(재고(shirt)).isEqualTo(100);
    }

    @Test
    void 알_수_없는_쿠폰_종류는_할인_없이_배송비만_계산한다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 100);
        couponRepository.save(new Coupon("ETC", 9, 0, 0));

        assertThat(주문한다(orderService, member, shirt, 1, "ETC")).isEqualTo(13_000);
    }

    @Test
    void 없는_쿠폰_코드면_NullPointerException이_나고_결제되지_않는다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 100);

        assertThatThrownBy(() -> 주문한다(orderService, member, shirt, 1, "NONE"))
                .isInstanceOf(NullPointerException.class);

        assertThat(paymentGateway.payments()).isEmpty();
    }

    // ---- 일요일 할인 ----

    @Test
    void 일요일에는_배송비를_더한_뒤_1000원을_뺀다() {
        OrderService sundayService = orderServiceOn(SUNDAY);
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 100);

        // 10,000 + 배송비 3,000 - 일요일 할인 1,000 = 12,000
        assertThat(주문한다(sundayService, member, shirt, 1, null)).isEqualTo(12_000);
    }

    @Test
    void 일요일에_할인_후_정확히_50000원이면_배송비_없이_1000원만_할인된다() {
        OrderService sundayService = orderServiceOn(SUNDAY);
        Member member = 회원(Grade.NORMAL);
        Product jacket = 상품("재킷", 50_000, 100);

        // 배송비 판단(50,000 → 0원) 후 일요일 할인(-1,000) = 49,000
        assertThat(주문한다(sundayService, member, jacket, 1, null)).isEqualTo(49_000);
    }

    // ---- 회원 ----

    @Test
    void 없는_회원이면_NoSuchElementException이_나고_재고가_줄지_않는다() {
        Product shirt = 상품("셔츠", 10_000, 100);

        assertThatThrownBy(() -> orderService.order(999L, List.of(shirt.getId()), List.of(1), null))
                .isInstanceOf(NoSuchElementException.class);

        assertThat(재고(shirt)).isEqualTo(100);
    }

    // ---- 외부 호출 ----

    @Test
    void 결제는_쿠폰_적용_후_최종_금액과_회원_카드번호로_한_번_한다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 100);

        주문한다(orderService, member, shirt, 1, null);

        assertThat(paymentGateway.payments())
                .containsExactly(new SpyPaymentGateway.Payment(member.getCardNo(), 13_000));
    }

    @Test
    void 주문_완료_알림은_회원_이메일로_최종_금액을_보낸다() {
        Member member = 회원(Grade.NORMAL);
        Product shirt = 상품("셔츠", 10_000, 100);

        주문한다(orderService, member, shirt, 1, null);

        assertThat(notificationGateway.notifications())
                .containsExactly(new SpyNotificationGateway.Notification(member.getEmail(), "주문 완료: 13000"));
    }

    // ---- 헬퍼 ----

    private OrderService orderServiceOn(LocalDate date) {
        ZoneId zone = ZoneId.systemDefault();
        Clock clock = Clock.fixed(date.atStartOfDay(zone).toInstant(), zone);
        return new OrderService(
                memberRepository, productRepository, couponRepository, clock, paymentGateway, notificationGateway);
    }

    private Member 회원(Grade grade) {
        return memberRepository.save(aMember().grade(grade).build());
    }

    private Product 상품(String name, int price, int stock) {
        return productRepository.save(aProduct().name(name).price(price).stock(stock).build());
    }

    private int 주문한다(OrderService service, Member member, Product product, int quantity, String couponCode) {
        return service.order(member.getId(), List.of(product.getId()), List.of(quantity), couponCode);
    }

    private int 재고(Product product) {
        return productRepository.findById(product.getId()).getStock();
    }
}
