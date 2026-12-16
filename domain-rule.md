# Domain 설계 및 테스트 규칙 (`domain-rule.md`)

《오브젝트》, 《엘리강트 오브젝트》, 《단위 테스트》 원칙을 바탕으로 이 프로젝트의 Domain 객체(`src/main/java/nextstep/**/domain/`)를 작성·점검할 때 적용하는 체크리스트입니다.

---

## 설계 규칙

- [ ] **1. 상태와 행동을 함께 둔다 (Tell, Don't Ask)**
  - 데이터를 꺼내 외부(Service 등)에서 계산·판단하지 말고, 그 상태를 가진 도메인 객체에 메시지를 보낸다.
  - 예: `Product.checkStock(quantity)`, `Product.calculatePrice(quantity)`, `Product.decreaseStock(quantity)`, `Grade.applyDiscount(amount)`, `Grade.isVip()`.

- [ ] **2. 게터·세터를 지양하고 도메인 의도가 드러나는 메서드를 제공한다**
  - 상태 변경용 `setter`는 제거하고, 행위 중심 메서드로 캡슐화한다. (단, JPA 엔티티의 응답 직렬화·식별자 조회용 `@Getter`와 `@NoArgsConstructor(PROTECTED)`는 허용하되 도메인 로직에서는 사용하지 않는다.)
  - 예: `Product`에서 `setStock()`을 제거하고 `decreaseStock()`을 제공. `OrderPricing`은 `withTotal()` 대신 `discount()`, `addFee()`, `markFreeShipping()`으로 의도를 표현.

- [ ] **3. 도메인 경계 안으로 `null`을 넘기거나 반환하지 않는다**
  - `null` 분기는 애플리케이션 경계(Service 등)에서 처리하고, 도메인 내부에는 Null Object(Special Case)나 명시적 객체를 전달한다.
  - 예: `OrderService.resolveCouponPolicy()`가 `couponCode == null`일 때 `NoEffectCouponPolicy`를 반환해 `Order` 내부의 `null` 분기를 제거.
  - 예외: 저장소에 없는 쿠폰 코드(`findByCode`가 `null`)는 기존 동작 보존을 위해 `CouponPolicyFactory.create(null)`에서 NPE가 난다(`CouponPolicyTest`에서 검증).

- [ ] **4. 컬렉션은 일급 컬렉션으로 감싸고 내부 컬렉션을 외부에 노출하지 않는다**
  - 컬렉션과 관련된 검증·집계·일괄 처리 책임을 일급 컬렉션에 모으고, 방어적 복사(`List.copyOf`)로 외부 변이를 막는다.
  - 예: `OrderLines`는 `public final class`로 `List<OrderLine>`을 캡슐화(`List.copyOf`)하고, 내부 리스트 접근자 없이 `checkStocks()`, `originalTotal()`, `decreaseStocks()`만 노출.

- [ ] **5. 값과 중간 계산 상태는 불변 객체로 만든다**
  - 값 객체와 정책 객체는 생성 후 상태가 변하지 않게(`record` 또는 `final` 필드) 설계하고, 계산 결과는 새 객체를 반환한다.
  - 예: `OrderPricing`, `OrderLine`, `FixedAmountCouponPolicy`, `FixedRateCouponPolicy`, `ShippingFeePolicy`, `SundayDiscountPolicy`.

- [ ] **6. 작은 객체·적은 의존성을 유지하고 생성자에 실행 로직을 넣지 않는다**
  - 주 생성자 1개만 필드를 초기화하고 부 생성자는 `this(...)`로 위임한다. 생성자에서는 I/O·외부 호출을 하지 않으며, 필요한 최소 타입에만 의존한다.
  - 예: `Order`는 주 생성자 1개와 기본 정책 위임 부 생성자 1개를 두고, `Member` 전체 대신 계산에 필요한 `Grade`만 의존.

- [ ] **7. 상속 대신 합성과 다형성(전략)으로 확장하고 구체 클래스는 `final`로 닫는다 (OCP)**
  - 변경 축이 늘어나는 규칙은 인터페이스와 전략 구현체로 분리하고, 구현 상속을 막기 위해 도메인 구체 클래스는 `final`(또는 `record`)로 선언한다.
  - 예외: JPA `@Entity`(`Member`, `Product`, `Coupon`)는 JPA 스펙상 `final`일 수 없으므로 `public class`를 유지하고, 상속 없이 행위만 노출한다.
  - 예: `CouponPolicy` 인터페이스 + 4개 구현체(`FixedAmountCouponPolicy`, `FixedRateCouponPolicy`, `FreeShippingCouponPolicy`, `NoEffectCouponPolicy`), 맵 기반 `CouponPolicyFactory`, `public final class Order`.

- [ ] **8. 질의(계산)와 명령(상태 변경)을 분리한다 (CQS)**
  - 값을 반환하는 순수 계산 메서드 안에서 영속 상태 변경이나 외부 부작용을 일으키지 않는다.
  - 예: `Order.calculateTotal(LocalDate)`(순수 계산)와 `Order.complete()`(결제 후 재고 차감)를 분리. `OrderLines`도 `checkStocks()`, `originalTotal()`, `decreaseStocks()`를 분리.

---

## 테스트 규칙

- [ ] **9. 도메인은 시간·외부 시스템에 직접 의존하지 않고 순수 값으로 단위 테스트한다**
  - 현재 시간(`LocalDate.now()`)이나 외부 호출(`static` 클라이언트)을 도메인에 넣지 않는다. Service에서 `Clock`으로 값을 꺼내 전달하고, 도메인은 순수 입력→출력으로 검증한다.
  - 예: `SundayDiscountPolicy.apply(OrderPricing, LocalDate)`, `Order.calculateTotal(LocalDate)`는 `Clock` 없이 `LocalDate.of(...)`만으로 테스트(`SundayDiscountPolicyTest`, `OrderTest`).

- [ ] **10. 구현 세부 사항이 아닌 식별 가능한 동작과 경계값을 검증한다**
  - 내부 구현이나 호출 순서에 결합된 목(Mock) 대신, 출력·상태·경계값(절사, 임계치 ±1, 예외, 부작용 없음)과 직접 만든 Fake/Spy로 리팩터링 내성을 지킨다.
  - 예: `GradeTest`(10,001원 절사), `ShippingFeePolicyTest`(49,999/50,000원 경계), `CouponPolicyTest`(원금 10,000원/9,999원 경계), `OrderServiceTest`(`SpyPaymentGateway`, `SpyNotificationGateway`, `Fake*Repository`).
