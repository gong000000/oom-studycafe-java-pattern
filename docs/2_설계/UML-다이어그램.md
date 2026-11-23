# UML 다이어그램

이 문서는 결과보고서에 사용한 액터·유스케이스, 클래스, 시퀀스 다이어그램을 원본 크기로 볼 수 있도록 모아 둔 문서다.  
PlantUML 원본은 `uml/`, 고해상도 PNG는 `uml-images/`에 있다.

## 1. 액터와 유스케이스

- 회원: 좌석 조회·예약·취소·연장, 입실·퇴실·외출·복귀, 음료 주문·취소, 결제·환불, 정액권, 포인트, 예약·결제 내역, 알림
- 관리자: 로그인·회원가입, 전체 예약 조회, 강제 취소·연장, 재고 조정, 매출 조회, 전체 알림
- 시스템 스케줄러: 저장·복원, 자동 알림

![액터와 유스케이스](uml-images/17_actors_usecase.png)

원본: `uml/01-actors-usecase.puml`

## 2. 전체 클래스 구조

UI → Application Service → Command/Domain/Pattern → Persistence 방향의 의존을 보여 준다.  
구체 객체 생성은 `StudyCafeApp`과 `CafeUiServices` 조립 지점에 모았다.  
`TicketResolver`가 정액권 해석을 `BookingService`에서 분리하고, `PaymentProcessor`가 `PaymentRequest`를 받는 공통 결제 계약을 사용한다.

![전체 클래스 구조](uml-images/18_class_overview.png)

원본: `uml/02-class-overview.puml`

## 3. 도메인 클래스 구조

좌석 Composite, 예약·주문, 결제·정액권·회원의 실제 필드와 관계를 보여 준다.  
`PaymentService`는 `BillQuoter`로 청구서를 만들고, `PaymentProcessor` 전략에 카드·현금·포인트 처리를 위임한다.  
결제 요청은 `PaymentRequest`로 통일하고, `Order`는 `Order.OrderMemento`로 상태 스냅샷을 은닉한다.  
`PricingDecorator`가 할인 Decorator의 공통 위임을 담당하고, `DiscountDecorator`는 할인 계산만 구현한다.  
`ReservationHistoryEntry`는 퇴실 후 청구를 위해 `reservationId`와 `CHECKED_OUT` 이력을 보관한다.

![도메인 클래스 구조](uml-images/19_class_domain.png)

원본: `uml/03-class-domain.puml`

## 4. 시퀀스 다이어그램

### 4.1 좌석 예약

회원 선택 → 가격 계산 → Command 트랜잭션 저장 → 알림 발행 순서다.  
예약·좌석 상태·예약 기록·이력은 하나의 `MacroCommand`로 묶인다.

![좌석 예약 시퀀스](uml-images/20_seq_reservation.png)

원본: `uml/04-sequence-reservation.puml`

### 4.2 음료 주문

주문 생성과 재고 차감을 `PlaceOrderCommand` 하나로 처리한다.  
저재고가 되면 `LowStockRule`이 관리자 알림 후보를 만든다.

![음료 주문 시퀀스](uml-images/21_seq_order.png)

원본: `uml/05-sequence-order.puml`

### 4.3 현금 결제·퇴실 후 청구

`BillQuoter` 구현인 `BillCalculator`가 미결제 항목을 모으고, `PaymentProcessor` 전략이 카드·현금·포인트를 처리한다.  
`PaymentPanel`은 현금 결제에서 받은 금액을 `PaymentRequest`에 담아 전달하고, `CashPaymentProcessor`가 부족 여부를 검증한다.  
환불 취소는 `PaymentProcessor.restore()`로 현금 재입력 없이 원결제를 복원한다.  
`BillCalculator`는 `CHECKED_OUT` 예약 이력을 읽어 퇴실 후에도 미결제 좌석 요금을 한 번만 청구한다.  
결제와 환불은 각각 `PayCommand`·`RefundCommand`로 저장·이력과 함께 롤백된다.

![결제·환불 시퀀스](uml-images/22_seq_payment.png)

원본: `uml/06-sequence-payment.puml`

### 4.4 정액권 구매·사용

정액권 구매는 상품 결제와 `PeriodPassBook` 등록을 묶고, 현금 결제이면 받은 금액을 결제까지 전달한다.  
예약 시 `PassRedemptionStrategy`가 0원 견적을 만든다.

![정액권 시퀀스](uml-images/23_seq_pass.png)

원본: `uml/07-sequence-pass.puml`

### 4.5 알림

명령 전후 `NotificationContext`를 비교하고, 규칙별 후보를 알림함에 저장한 뒤에만 발행한다.

![알림 시퀀스](uml-images/24_seq_notification.png)

원본: `uml/08-sequence-notification.puml`

### 4.6 Command 트랜잭션

검증 → 실행 → 저장 → 이력 → 통지 순서를 고정하고, 실패 시 Macro가 역순으로 복구한다.

![Command 시퀀스](uml-images/25_seq_command.png)

원본: `uml/09-sequence-command.puml`
