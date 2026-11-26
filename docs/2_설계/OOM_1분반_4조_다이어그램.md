# UML 다이어그램

이 문서는 무인 스터디카페 시스템의 구조와 동작을 여러 관점에서 읽기 위한 다이어그램 모음이다.
PlantUML 원본은 `uml/`, 고해상도 PNG는 `uml-images/`에 있으며, `UML-다이어그램.pdf`에서 한 번에 볼 수 있다.

다이어그램은 다음 순서로 읽으면 전체 시스템을 이해하기 쉽다.

1. 액터와 유스케이스 — 시스템이 제공하는 가치
2. 전체 아키텍처 — 계층·포트·조립
3. 도메인 모델 — 상태와 저장 단위
4. 시퀀스 — 실제 호출 순서
5. 상태 기계 — 좌석·주문 생명주기
6. 구조 상세 — Command·요금·결제
7. 저장·복구 — 파일 스냅샷과 잠금

## 1. 액터와 유스케이스

- 회원: 좌석 조회·예약·취소·연장, 입실·퇴실·외출·복귀, 음료 주문, 결제, 정액권, 포인트, 내역, 알림
- 관리자: 전체 예약 조회, 강제 취소·연장, 주문 상태·재고 조정, 환불, 매출 조회, 전체 알림
- 시스템 스케줄러: 저장·복원, 시간 기반 알림 평가

UML에서 액터는 서로 직접 연결하지 않고, 각 액터가 사용하는 유스케이스와만 연관된다. 따라서 액터끼리 화살표가 겹치지 않는 것이 정상이다.

![액터와 유스케이스](uml-images/17_actors_usecase.png)

원본: `uml/01-actors-usecase.puml`
결제는 카드·현금·포인트 Strategy를 선택하고 `PayCommand`가 승인·저장을 하나로 묶는다. 외부 PG 연동은 승인 시뮬레이션이다.

## 2. 전체 시스템 아키텍처

UI → Application Service → Ports/Command/Domain → Persistence 방향의 의존을 보여 준다.
`StudyCafeApp`이 Composition Root로서 서비스·Command·Strategy·NotificationRule을 생성자 주입으로 조립한다.

![전체 시스템 아키텍처](uml-images/18_class_overview.png)

원본: `uml/02-class-overview.puml`
`CommandBus`·`PriceQuoter`·`BillQuoter`·`PaymentProcessor`·`NotificationRegistry`가 계층 사이의 포트 역할을 한다.

## 3. 도메인 모델

좌석 Composite, 예약·주문, 회원, 결제·정액권의 실제 필드와 관계를 보여 준다.
`Seat`는 State Context이자 Memento Originator이고, `Order`는 `Order.OrderMemento`로 상태 스냅샷을 은닉한다.

![도메인 모델](uml-images/19_class_domain.png)

원본: `uml/03-class-domain.puml`
`ReservationHistoryEntry`는 `reservationId`와 `CHECKED_OUT` 이력을 보관해 퇴실 후 청구의 근거가 된다.
`PaymentBook`은 `coversReservation()`·`coversOrder()`로 중복 결제를 막는다.

## 4. 시퀀스 다이어그램

### 4.1 좌석 예약

회원 선택 → 정책·요금 계산 → Command 트랜잭션 저장 → 알림 발행 순서다.
예약·좌석 상태·예약 기록·이력·정액권 차감은 하나의 `MacroCommand`로 묶인다.

![좌석 예약 시퀀스](uml-images/20_seq_reservation.png)

원본: `uml/04-sequence-reservation.puml`

### 4.2 음료 주문

`PlaceOrderCommand`가 주문 생성과 재고 차감을 하나로 처리한다.
재고 부족 시 주문을 제거하고, 성공 시 `LowStockRule`이 관리자 저재고 알림 후보를 만든다.

![음료 주문 시퀀스](uml-images/21_seq_order.png)

원본: `uml/05-sequence-order.puml`

### 4.3 결제·환불·퇴실 후 청구

`BillQuoter` 구현인 `BillCalculator`가 활성 예약·`CHECKED_OUT` 이력·미결제 음료를 모은다.
`PaymentProcessor`는 `PaymentRequest`를 받는 동일한 계약으로 카드·현금·포인트를 처리한다.
결제가 성공하면 `PaymentService.payWithReceipt()`가 `PaymentReceipt`로 결제와 `Bill` 스냅샷을 함께 반환하고
`PaymentPanel`이 영수증을 표시한다. 현금 부족 시 결제를 거부하고, 관리자 환불 취소는 `restore()`로
현금 재입력 없이 원결제를 복원한다.

![결제·환불 시퀀스](uml-images/22_seq_payment.png)

원본: `uml/06-sequence-payment.puml`

### 4.4 정액권 구매·사용

정액권 구매는 상품 결제와 `PeriodPassBook` 등록을 하나의 `MacroCommand`로 묶는다.
예약 시 `TicketResolver`가 보유 정액권을 확인하고 `PassRedemptionStrategy`가 0원 견적을 만든다.
취소·전체 초기화는 `RestorePeriodPassCommand`·`RestoreAllPeriodPassUsagesCommand`로 잔여 횟수를 복원한다.

![정액권 시퀀스](uml-images/23_seq_pass.png)

원본: `uml/07-sequence-pass.puml`

### 4.5 알림

명령 전후 `NotificationContext`를 비교하고, 규칙별 후보를 알림함에 저장한 뒤에만 발행한다.
`NotificationCoordinator`는 옵저버가 아니라 저장 시점의 후보 생성기이며, `NotificationSubject`가 수신자별로 전달한다.

![알림 시퀀스](uml-images/24_seq_notification.png)

원본: `uml/08-sequence-notification.puml`

### 4.6 Command 트랜잭션

검증 → 실행 → 저장 → 이력 → 통지 → 발행 순서를 고정한다.
실패 시 `MacroCommand`가 완료된 part를 역순 복구하고, 저장 실패는 `CommitHook`이 rollback한다.

![Command 트랜잭션 시퀀스](uml-images/25_seq_command.png)

원본: `uml/09-sequence-command.puml`

## 5. 상태 기계

### 5.1 좌석 상태

`EmptyState`·`ReservedState`·`OccupiedState`·`AwayState`·`CleaningState`가 전이표를 소유한다.
`allows()`와 실제 전이가 같은 `transitions()` 맵을 쓰며, `CLEAN`은 `SeatReadiness.ready(readyKey)`를 기록한다.

![좌석 상태 기계](uml-images/26_state_seat.png)

원본: `uml/10-state-seat.puml`

### 5.2 주문 상태

접수 → 제조 중 → 제조 완료 → 수령 완료의 흐름과 접수 → 취소 전이를 보여 준다.
취소는 `OrderCommands.cancel`이 상태 전이와 재고 복원을 함께 묶는다.

![주문 상태 기계](uml-images/27_state_order.png)

원본: `uml/11-state-order.puml`

## 6. 구조 상세

### 6.1 Command 아키텍처

`Command`·`AbstractCommand`·`SnapshotCommand`·`MacroCommand`·`TimeGuardedCommand`와
`CommandManager`·`CommandTransaction`·`CommitHook`·`CommandAction`의 관계를 보여 준다.

![Command 아키텍처](uml-images/28_command_architecture.png)

원본: `uml/12-command-architecture.puml`
`CommandTransaction`이 `validateExecute()` 후 `execute()`를 호출하고, 보상 경로는 검증 없이 `execute/undo`만 사용한다.

### 6.2 요금 Strategy·Decorator

`PricingStrategy`·`TicketTypeStrategy`·`PricingDecorator`·`DiscountDecorator`와
`PricingService`·`PricingStrategyResolver`·`PricingQuote`의 관계를 보여 준다.

![요금 Strategy·Decorator](uml-images/29_pricing_strategy.png)

원본: `uml/13-pricing-strategy.puml`
전략 선택은 `ticketType()` 인덱스로 수행하고, 추가 요금은 `PricingService`가 최외곽에서 한 번만 더한다.

### 6.3 결제 모델

`BillQuoter`·`BillCalculator`·`Bill`·`PaymentRequest`·`PaymentReceipt`·`PaymentProcessor`·`PaymentBook`과
`PayCommand`·`RefundCommand`의 관계를 보여 준다. `PaymentService.payWithReceipt()`는 결제 성공 시
`Payment`와 `Bill` 스냅샷을 `PaymentReceipt`로 묶어 반환한다.

![결제 모델](uml-images/30_payment_model.png)

원본: `uml/14-payment-model.puml`
모든 결제 수단은 `pay(Member, PaymentRequest)`를 구현하고, 현금만 `cashReceivedWon`을 검증한다.

## 7. 저장·복구

`CafeSession`이 좌석·회원·주문·예약·알림·재고·결제·정액권·이력을 `OperationalSnapshot`으로 묶는다.
`FileDataStore`는 `generation-N` 디렉터리에 원자 기록하고, `.operational.lock`으로 동시 저장을 막는다.

![저장·복구 아키텍처](uml-images/31_persistence.png)

원본: `uml/15-persistence.puml`
저장 실패 시 이전 generation을 보존하고, `StaleRevisionException`으로 다른 실행과의 충돌을 감지한다.

## 8. 읽는 순서

- 전체 구조를 먼저 보려면 **18 → 19 → 28 → 31**
- 예약이 어떻게 저장되는지 보려면 **20 → 25 → 31**
- 결제와 퇴실 후 청구를 보려면 **22 → 30**
- 좌석·주문 생명주기를 보려면 **26 → 27**
- 알림과 구독을 보려면 **24**
