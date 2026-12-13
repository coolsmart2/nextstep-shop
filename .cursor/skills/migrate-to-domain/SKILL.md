---
name: migrate-to-domain
description: >-
  Service 레이어의 비즈니스 로직을 Domain 객체로 점진적으로 리팩터링한다.
  Cucumber E2E 테스트와 특성화 테스트로 안전망을 구축한 뒤 Extract Method,
  Leaf Node 우선 TDD 이동, Service 정리, domain-rule.md 기반 도메인 리팩터링 순서로 진행한다.
  사용자가 Service 로직을 Domain으로 이동하거나 migrate-to-domain 리팩터링을 요청할 때 사용한다.
disable-model-invocation: true
---

# Service → Domain 점진적 리팩터링

## 실행 원칙

- **단계별 승인 생략**: 각 단계마다 사용자 승인을 기다리지 않고 0-1단계부터 4단계까지 연속으로 진행한다.
- **동작 보존**: 리팩터링 전후로 외부 동작(API 응답, 예외 타입·메시지, 영속 상태)이 동일하게 유지되어야 한다.
- **단계별 검증**: 각 단계를 마칠 때마다 테스트를 실행해 통과를 확인한 뒤 다음 단계로 넘어간다. 실패 시 원인을 해결할 때까지 다음 단계로 진행하지 않는다.

## 진행 체크리스트

작업 시작 시 아래 체크리스트를 기준으로 진행 상황을 추적한다.

```
- [ ] 0-1단계: 안전망 1 - Cucumber E2E 테스트 추가
- [ ] 0-2단계: 안전망 2 - Service 메서드에 대한 특성화 테스트 추가
- [ ] 1단계: (필요 시) Service → Domain 이동할 로직을 Extract Method 리팩터링
- [ ] 2단계: Leaf Node Domain 객체부터 TDD로 로직 이동
- [ ] 3단계: 모든 로직 이동 후 Service 리팩터링 및 E2E·특성화 테스트 검증
- [ ] 4단계: domain-rule.md 규칙에 따라 Domain 객체 리팩터링
```

---

## 단계별 수행 절차

### 0-1단계: 안전망 1 - Cucumber E2E 테스트 추가

1. 대상 Service 메서드가 처리하는 API 엔드포인트와 핵심 시나리오(정상 흐름, 할인·조건 분기, 경계값, 예외 케이스)를 파악한다.
2. `src/acceptance/resources/features/`에 `.feature` 파일을 추가하거나 기존 feature에 시나리오를 보강한다.
3. 기존 한국어 DSL과 컨벤션에 맞춰 스텝 정의(`src/acceptance/java/nextstep/acceptance/steps/`)와 API/상태 헬퍼(`src/acceptance/java/nextstep/acceptance/support/`)를 작성한다.
4. 인수 테스트를 실행해 모두 통과하는지 확인한다.
   ```bash
   ./gradlew acceptanceTest
   ```

### 0-2단계: 안전망 2 - Service 메서드에 대한 특성화 테스트 추가

1. `src/test/java/nextstep/.../application/`에 대상 Service 메서드의 현재 동작을 고정하는 특성화 테스트(Characterization Test)를 작성한다.
2. Spring 컨텍스트 없이 빠르게 실행되도록 `src/test/java/nextstep/fake/`의 `Fake*Repository`와 `src/test/java/nextstep/fixture/`의 `*Builder`를 활용한다.
3. Service 내부의 모든 조건 분기, 경계값, 예외 상황, 도메인 객체 상태 변화(예: 재고 차감)를 빠짐없이 검증한다.
4. 단위 테스트를 실행해 통과를 확인한다.
   ```bash
   ./gradlew test
   ```

### 1단계: 필요하다 생각할 경우 Service → Domain 이동할 로직을 Extract Method 리팩터링

1. 대상 Service 메서드가 길거나 여러 책임이 뒤섞여 있어 Domain으로 바로 옮기기 어렵다고 판단되면, 이동할 비즈니스 로직 단위로 `private` 메서드를 추출한다.
2. 이미 로직 경계가 명확하고 단순하다면 이 단계를 건너뛴다.
3. 메서드 추출 후 `./gradlew test`를 실행해 특성화 테스트가 깨지지 않았는지 확인한다.

### 2단계: Leaf Node에 해당하는 Domain 객체부터 로직 이동 (TDD)

1. 이동 대상 로직이 관여하는 Domain 객체들의 의존 관계를 파악한다.
2. 다른 Domain 객체에 의존하지 않는 **Leaf Node** Domain 객체부터 시작해, 이를 조합하는 상위 Domain 객체 순서로 로직을 이동한다.
3. 각 로직 이동은 **TDD(Red → Green → Refactor)** 사이클로 진행한다:
   - **Red**: `src/test/java/nextstep/.../domain/`에 해당 Domain 객체의 단위 테스트를 먼저 작성하고 실패를 확인한다.
   - **Green**: Domain 객체에 로직을 구현해 테스트를 통과시킨다.
   - **Refactor**: 중복 제거, 의도가 드러나는 메서드명·객체 구조 정리 후 테스트를 재실행한다.
4. Domain에 구현한 메서드를 Service에서 호출하도록 점진적으로 위임하고, 매 이동마다 `./gradlew test`로 회귀가 없는지 확인한다.

### 3단계: 모든 로직을 Domain 객체로 이동 후 Service 리팩터링

1. 계산, 검증, 정책 판단, 상태 변경 등 비즈니스 로직이 Service에 남아 있지 않은지 점검한다.
2. Service는 다음 역할만 담당하도록 간결하게 리팩터링한다:
   - 트랜잭션 경계 관리
   - Repository를 통한 엔티티 조회 및 저장
   - 외부 시스템 호출 및 Domain 객체 간 조율(Orchestration)
3. 전체 테스트를 실행해 0-1단계 E2E 테스트, 0-2단계 특성화 테스트, 2단계 Domain 단위 테스트가 모두 성공하는지 확인한다.
   ```bash
   ./gradlew check
   ```

### 4단계: `domain-rule.md` 규칙에 따라 리팩터링이 필요한 Domain 객체 리팩터링

1. 프로젝트 내에서 `domain-rule.md` 파일을 찾아 읽는다.
   - 파일이 존재하지 않으면 이 단계를 임의로 추측해 적용하지 말고, 최종 보고에 `domain-rule.md`를 찾지 못했음을 명시한다.
2. 이번 작업에서 생성하거나 수정한 Domain 객체들이 `domain-rule.md`의 모든 규칙을 준수하는지 점검한다.
3. 규칙에 어긋나거나 개선이 필요한 Domain 객체를 리팩터링하고, 필요 시 해당 Domain 단위 테스트를 보완한다.
4. 전체 테스트를 다시 실행해 최종 통과를 확인한다.
   ```bash
   ./gradlew check
   ```

---

## 완료 보고

모든 단계가 끝나면 아래 항목을 간결하게 요약한다.
- 추가·수정한 Cucumber E2E 테스트 및 Service 특성화 테스트
- Leaf Node부터 이동한 Domain 로직과 추가한 Domain 단위 테스트
- Service 리팩터링 요약
- `domain-rule.md` 규칙 적용 내역 (또는 파일 미존재 안내)
- `./gradlew check` 실행 결과
