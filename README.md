# 무인 스터디카페 좌석 예약 시스템

객체지향모델링 수업의 디자인 패턴 학습을 위한 Java Swing 기반 무인 스터디카페 프로젝트이다. 비회원·회원이 좌석을 조회하고 예약·입실·퇴실하며, 음료를 주문·결제한다.

## 현재 구현 상태

좌석 상태 전이, 명령 기록·되돌리기, 요금 정책 교체, 예약 기록 저장, 파일 저장을 구현했다. 좌석은 1–3층 46석(오픈석·포커스룸·스터디룸·회의실·라운지석·전화부스)으로 구성되고, 예약 시 선택한 이용 시간과 좌석 종류에 따라 요금과 예약 가능 시간이 달라진다. 회의실은 2–6시간, 포커스룸·스터디룸은 최대 6시간, 라운지석은 2–4시간, 전화부스는 최대 2시간만 예약할 수 있다. 요금은 시간제 전략 위에 심야·주말·해피아워 할인 Decorator를 겹쳐 적용한다. 정액권은 고정가 상품이라 할인 체인에 넣지 않는다. 예약과 예약 기록은 하나의 명령으로 묶여 함께 실행되고 함께 되돌려진다. 좌석은 건물→층→Zone→좌석 트리(Composite)로 묶어 구역·층·건물 단위의 좌석 수·수용 인원·상태별 현황을 같은 방식으로 집계하며, 좌석 현황 화면은 이 트리를 따라 구역을 그린다.

회원·관리자 로그인과 F-10 알림을 연결했다. 회원에게 예약 완료, 입실 가능, 이용 중 종료 10분 전 퇴실 예정, 청소를 마친 좌석의 준비 완료를 알린다. 좌석 준비 완료는 해당 좌석을 다음으로 예약한 회원에게 전달한다. 관리자는 음료 주문 후 재고가 기준 수량 이하일 때 알림을 받는다. 알림함은 로그아웃이나 프로그램 재시작 후에도 조회할 수 있고, 지운 알림은 다시 표시되지 않는다.

저장은 `OperationalSnapshot` 단위로 `data/generation-*`에 원자 기록된다. 좌석은 추상 Product `Seat`와 `OpenSeat`·`FocusRoomSeat`·`StudyRoomSeat`·`MeetingRoomSeat`·`LoungeSeat`·`PhoneBoothSeat` ConcreteProduct로 저장된다. 결제·환불·정액권·정액권 사용 이력·예약 이력도 같은 스냅샷에 포함되며, 이전 저장본에 없는 파일은 빈 목록으로 읽는다.

- Java 파일: main 218개, test 62개
- 테스트: `mvn clean verify` 기준 411개 통과
- 소스 주석: 클래스·핵심 메서드에 간단한 역할 설명 추가

## 주요 기능

- 좌석 현황 조회 (빈좌석·예약·사용중·외출·퇴실정리중), 좌석 유형·수용 인원 표시 (오픈석·포커스룸·스터디룸·회의실·라운지석·전화부스)
- 1–3층 46석 배치, 구역 제목과 하단 요약에 빈좌석 수 표시, 층·상태 필터와 이름 검색, 상태에 따라 버튼이 켜지고 꺼지는 좌석 작업 패널
- 시험기간 프리셋 (`-Dstudycafe.setup=exam`): 포커스룸 강화 48석 배치·시험기간 요금·기본 재고·할인 정책을 `CafeSetups` 레지스트리에서 선택
- 좌석 예약·취소·연장 및 입실·퇴실·외출·복귀 처리, 예약 요금 계산
- 음료 10종(커피·차·에이드·병음료) 주문·수량 및 제조·수령·취소 처리, 재고 차감·복원과 저재고 알림
- 이용 옵션 (모니터·무소음 키보드·음료 무제한) 선택과 주문 금액 합산
- 예약 내역 조회 (회원 본인 예약, 관리자 전체 예약, 예약 취소·연장)
- 관리자 재고 변경, 부족 재고 표시와 변경 결과 안내 (재고 변경도 Command로 기록·되돌리기)
- 요금 정책 선택과 좌석 요금 계산·견적 (시간제 + 심야·주말·해피아워 할인 Decorator, 정액권은 고정가)
- 결제·환불 (카드·현금·포인트, 신규 회원 웰컴 포인트 10,000원, 관리자 부분·전액 환불·영수증 발급)
- 정액권 상품 (4·8·12주 구매·회원 등록, 예약 시 1회 차감, 취소·전체 초기화 시 복원)
- 포인트 충전 상품 (카드·현금 충전, 충전 취소 시 포인트 회수와 원결제 수단 환불)
- 관리자 매출 통계 (일별·월별 매출, 결제 수단별 매출, 음료별 판매, 좌석 이용률)
- 예약 내역 조회 및 상태 변경 알림 (예약 완료·입실 가능·퇴실 예정·좌석 준비·재고 부족)
- 로그인 계정별 알림함 조회·알림 지우기, 지운 알림 재표시 방지, 관리자 전체 알림과 회원 본인 알림 분리
- 파일 저장과 명령 단위 트랜잭션 (실패 시 메모리 상태 롤백, 중복 저장 정책 거부)

## 개발 환경

- Java 21 / Swing
- NetBeans IDE / Maven
- JUnit 5 (Maven 단위 테스트)

## 적용 디자인 패턴

| 패턴 | 적용 대상 |
| --- | --- |
| State | `seat.state.SeatState`, `order.state.OrderState` — 전이표 기반 State로, Context는 `state = state.전이()` 위임만 하며 분기 없음. 좌석과 주문 모두 ConcreteState의 `transitions()` 맵 하나에서 허용 연산과 다음 상태를 함께 선언해 `allows()`와 실제 전이가 같은 진실 공급원을 쓴다. `reset()`은 `RESET` 전이로 처리하고, 연장 가능 여부는 상태 변화가 없는 `allowsExtension()` 질의로 분리했다. 상태별 라벨은 `SeatStatus`/`OrderStatus`, 알림 종류는 `SeatState.dueNotice()`가 답한다. `getState()`는 조회용으로만 쓰고 상태 변경은 전이 메서드로만 하며, 청소 후 준비 키는 `SeatReadiness` 값 객체로 묶었다. 좌석 스냅샷은 `Seat.SeatMemento`, 주문 스냅샷은 `Order.OrderMemento`로 은닉해 외부에서 임의의 상태를 주입하지 못하게 했다. `Seat`은 `SeatTransitionContext`를 공개 구현하지 않고 합성된 컨텍스트로 `reserve`·`clean`·`reset`의 준비 키 갱신을 상태 전이 경로 안에서 처리하며, 테스트 픽스처 `TestSeatTransitionContext`로 대체한다 |
| Command | `core.command` — `Command`·`AbstractCommand`·`SnapshotCommand`(실행 골격 고정)·`CommandManager`(Invoker)·`CommandTransaction`(트랜잭션 조정)·`MacroCommand`(복합 명령). `CommandBus`를 `CommandExecutor`·`CommandHistoryControl`·`CommandEvents`로 분리해 서비스는 실행 계약만 의존한다. `Command`는 `execute()/undo()`와 `validateExecute()/validateUndo()` 훅만 둔다. `CommandTransaction`이 진입 시 검증한 뒤 실행하고, 저장 실패 보상은 `execute()/undo()`를 직접 호출해 시간 가드를 다시 평가하지 않는다. `CommandAction`이 `CommitPhase`를 직접 보유해 이름 문자열 변환도 제거했다. 저장 트랜잭션은 `core.persistence`의 `CommitHook`·`CommitGuard`와 `CommitPhase`로 분리하고, Command 코어는 `core.persistence`만 의존한다. 이력은 `CommandHistory`, 통지는 `CommandNotifier`로 분리. 좌석·예약·주문 조립은 `SeatCommands`·`BookingCommands`·`OrderCommands`가 담당하고, `StockService`/`AdjustStockCommand`로 재고를 조정한다. 가드 없는 서비스 경로는 패키지 내부로 제한하고 `CommandGuard.NONE`을 명시한다 |
| Observer | `notification.NotificationSubject` + `NotificationObserver` + `NotificationRegistry` + `Subscription` + `Recipient`(Member/Admin) — 구독마다 독립적인 해제 핸들을 제공하고 옵저버 예외를 격리한다. `Notification`은 `Recipient`를 직접 보유하며, `NotificationInbox`는 알림함과 삭제된 알림 ID를 관리한다. `CafeSession`은 알림 추가와 삭제에 같은 저장 경로를 사용하고, 저장 성공 후 알림함을 갱신한다. `notification.NotificationCoordinator`는 명령 전후 `NotificationContext`를 만들고 `NotificationRule` 목록을 순회해 후보를 모으며, `CafeSession.notificationStore()`가 구현하는 `NotificationStore` 포트로 저장한다. `ReservationConfirmedRule`·`LowStockRule`·`DueNotificationRule`이 알림 종류별 규칙을 담당하며, 저장된 새 알림은 `NotificationPublisher`로 발행해 `NotificationSubject`가 해당 구독자에게 전달한다. `CommandListener`와 `CommandFileLogger`는 명령 생명주기용 별도 Observer로 연결한다. `NotificationCoordinator`는 옵저버가 아니라 명령 저장 시점에 알림 후보를 만드는 이벤트 생산자이며, `NotificationRule` 목록은 규칙 Strategy로 다룬다. |
| Strategy | `pricing` — `PricingStrategy.ticketType()`으로 `PricingStrategyResolver`가 정확히 하나의 전략을 찾고, 미등록 이용권 타입은 거부한다. `PricingService`는 선택된 전략의 `calculate()`로 기본 요금을 계산한 뒤 `SeatSurchargePolicy` 추가 요금을 최외곽에서 한 번 더한다. `HourlyStrategy`는 `SeatSurchargePolicy.full()`로 좌석 추가 요금을 반영하고, `PeriodPassStrategy`는 고정가 상품이라 추가 요금을 받지 않으며, 보유 정액권 사용은 `PassRedemptionStrategy`가 0원으로 계산한다. `BookingService`는 `TicketResolver`로 정액권 소유 확인과 `PassRedemption` 변환을 분리해 서비스의 이용권 타입 분기를 없앴다. `TicketSelection`은 sealed 계층이라 이용권 타입이 의도적으로 닫혀 있고, `HourlyStrategy`·`PeriodPassStrategy`·`PassRedemptionStrategy`는 `TicketTypeStrategy`를 상속해 계산 규칙만 구현한다. `TicketTypeStrategy`는 Strategy 구현을 위한 공통 골격(Template Method)이며, 같은 요청에 서로 다른 계산법을 갈아 끼우는 축은 `DiscountPolicy`(심야·주말·해피아워)다. 결제 수단 선택도 `PaymentProcessor` 전략에 `List` 주입으로 확장하고, 모든 처리기는 `PaymentRequest`를 받는 동일한 `pay` 계약을 구현한다. |
| Decorator | `pricing.DiscountDecorator`(ConcreteDecorator) — `DiscountDecorator`가 `PricingStrategy base`를 보유해 Component 연관을 형성하고, `DiscountPolicy`를 적용한다. 위임을 담당하는 추상 `PricingDecorator`를 두고 `DiscountDecorator`는 `calculate()`만 오버라이드하며, 좌석 추가 요금은 `PricingService`가 전략의 `seatSurchargePolicy()`로 계산해 할인된 기본 요금 위에 한 번만 더한다. `NightDiscountPolicy`·`WeekendDiscountPolicy`·`HappyHourDiscountPolicy`·`WeekdayOnlyDiscountDecorator`를 조합하며, 같은 할인이 겹치면 원가를 기준으로 각 할인율을 합산해 적용한다(토요일 심야 3000원 → 심야 20% + 주말 10% → 2100원). 적용 순서와 무관하게 같은 금액이 나오는 점은 테스트로 고정했다. 정액권(`PeriodPassStrategy`)은 고정가 상품이라 할인 체인 밖에 두며, 심야 시간대에도 할인이 붙지 않음을 테스트로 고정했다. 평일 조건은 `WeekdayOnlyDiscountDecorator` 래퍼로 분리해 해피아워 정책이 주말을 알 필요가 없다. 할인율 검증은 `DiscountPolicy.requirePercent()` 한 곳에 모았고, `DiscountPolicy.applyDiscount()`이 할인액을 계산하고 `PricingQuote.withDiscountedFee()`는 금액과 정책 이름만 반영한다. 좌석 추가 요금은 할인 대상이 아니라 할인 후 금액에 더한다 |
| Factory Method | `seat.model.SeatFactory` — `@FunctionalInterface`의 `createSeat`를 `SeatFactories`가 생성자 참조(`OpenSeat::new` 등)로 제공하는 함수형 Factory Method다. Creator 서브클래스 대신 메서드 참조를 쓰지만 `createSeats` 기본 메서드가 범위 생성을 고정하고, Product 생성자를 package-private으로 제한해 외부는 팩토리로만 좌석을 만든다. 추상 Product `Seat`를 `OpenSeat`·`FocusRoomSeat`·`StudyRoomSeat`·`MeetingRoomSeat`·`LoungeSeat`·`PhoneBoothSeat`가 구현하며, 좌석 종류마다 예약 가능 시간 규칙(`minReservationHours`/`maxReservationHours`)과 추가 요금·수용 인원이 다르다. 기본 배치는 `SeatLayout.standard()` 46석, 시험기간 배치는 `SeatLayout.exam()` 48석이다. 저장된 운영 스냅샷이 있으면 기존 좌석 배치를 복원하므로 setup 변경은 새 데이터 폴더에서 적용된다 |
| Composite | `seat.model.SeatComponent` — Leaf `Seat`와 Composite `SeatGroup`이 `getName`·`seatCount`·`statusCounts`·`seats`를 같은 계약으로 제공한다. 수용 인원·추가 요금은 `Seat` 전용 연산으로 두어 Component 계약에 Leaf 전용 의미를 섞지 않는다. `SeatGroup`의 하위 클래스 `Zone`(좌석)·`Floor`(Zone)·`Building`(층)은 각 연산을 자식에게 재귀로 위임하고, 합계·정렬·중복 검사는 `SeatGroup` 한 곳에만 둔다. 자식 추가는 타입별 `add`로만 가능해 `Zone`은 다른 구역의 좌석을, `Floor`는 다른 층의 Zone을 거부하고, 같은 번호의 자식이 이미 있으면 모든 그룹이 거부하며, 자식 목록은 불변 복사본으로만 노출한다. `Building.from(seats)`가 좌석 목록으로 트리를 조립하고 저장하지 않으므로 `Seat` 직렬화 형식은 바뀌지 않는다. 새 좌석 종류는 `Seat` 하위 클래스만 추가하면 집계에 포함된다. `CafeSession.building()`이 트리를 보관하고 `SeatBoardPanel`이 이를 층·Zone으로 순회해 구역을 그린다 |
| Singleton | 좌석·주문 상태 10종은 private 생성자 + `public static final INSTANCE` + `readResolve()`를 갖춘 무상태 싱글턴이다. `SeatFactories`의 팩토리 메서드 6종은 상태를 가지지 않아 싱글턴으로 공유하지 않고 메서드 참조를 필요할 때 만든다. `DataStoreRegistry`는 `instance()`로 프로세스 단일 인스턴스를 보장하고, 경로별 `FileDataStore`와 락을 하나의 Entry로 공유한다. `Recipient.Admin`은 enum 싱글턴이다. 동시에 같은 경로를 열어도 같은 Store와 락을 받는지 테스트로 고정했다. `CommandManager`·`CafeSession` 같은 상태 보유 객체는 싱글턴으로 만들지 않고 `StudyCafeApp`에서 주입한다 |

결제 수단 선택은 `payment.PaymentProcessor` 전략(CARD·CASH·POINT)으로 분리했고, 결제·환불 실행은 `PayCommand`·`RefundCommand`로 Command 흐름에 연결했다. `PaymentRequest`가 결제 금액과 받은 현금을 함께 전달하므로 `PayCommand`의 처리기 타입 분기가 없고, `CashPaymentProcessor`가 수납 부족을 검증한다. 환불 취소는 `PaymentProcessor.restore()`로 현금을 다시 입력받지 않고 원결제를 복원한다.

필수 8개 패턴 외에 `Seat.SeatMemento`·`Order.OrderMemento`(Memento), `AbstractCommand.execute()`→`doExecute()`와 `TicketTypeStrategy.calculate()`(Template Method), `CommandChain`(Builder), `CommandGuard.NONE`·`CommitHook.NONE`(Null Object)을 사용한다. `MacroCommand`는 매크로 안에 매크로를 넣을 수 있는 재귀 Composite이고, `TimeGuardedCommand`는 Command를 감싸 실행 전 검사를 더하는 Decorator다.

현금 결제는 `PaymentPanel`에서 받은 현금을 입력받아 서비스 결제·정액권 구매·포인트 충전에 전달한다. `CashPaymentProcessor`는 받은 금액이 결제 금액보다 적으면 결제를 거부하고, 초과 금액은 결제 기록의 실제 결제 금액만 남긴다. 현금 입력은 현금 결제에서만 활성화하고, 결제 성공·결제 수단 변경·회원 변경 시 초기화한다. 퇴실 후에는 `ReservationHistoryEntry.reservationId()`와 `BillCalculator`가 `CHECKED_OUT` 이력을 읽어 미결제 좌석 요금을 한 번만 청구한다. 매출 통계는 `sales.SalesService`가 결제·환불·예약·주문을 읽어 일별·월별 매출과 좌석 이용률을 계산하며, 결제/환불 스냅샷과 함께 저장된다. 정액권은 `pass.PeriodPassBook`이 구매·등록·잔여 횟수 차감·복원을 담당하고, 포인트 충전은 `payment.PointChargeService`가 `AddPointsCommand`와 결제 Command를 묶어 처리한다. 이용 옵션은 `option.OrderOption` 합산으로 요금을 계산하고, 동시 예약은 `booking.ReservationLocks`가 좌석별로 직렬화한다. `PaymentService.payWithReceipt()`는 실제 결제에 사용한 청구서와 결제 정보를 `PaymentReceipt`로 반환한다. `PaymentPanel`은 결제·정액권 구매·포인트 충전 성공 후 영수증을 표시한다. 영수증에는 결제 번호·회원·시각·수단·항목별 금액·합계를 표시하고, 현금 결제에는 수령액과 거스름돈을 함께 표시한다. 결제나 저장이 실패하면 영수증을 표시하지 않는다.

카페 운영 프리셋(평상시·시험기간)은 패턴으로 포장하지 않고 `common.CafeSetup` record와 `common.CafeSetups` 레지스트리로 관리한다. `CafeConfig.load(...)`가 `-Dstudycafe.setup` 값을 받아 좌석 배치·요금표·초기 재고·할인 정책 목록을 한 번에 고르며, 설정은 `StudyCafeApp` 조립 지점에서 생성해 생성자 주입한다.

Command의 `Command`·ConcreteCommand·Receiver·Invoker는 패턴의 핵심 참여자이고, Undo/Redo·Macro·`CommandTransaction`/`CommitHook`은 애플리케이션 확장 기능이다. 발표에서는 이 두 층을 구분해 설명한다.

## 협업 방식

- 기본 브랜치: `main`
- 기능 브랜치: `feature-이름약자-번호/기능명`
  - 예: `feature-rdy-01/seat-state`
  - 이름 약자: 류동엽 `rdy`, 강동우 `kdw`, 권준한 `kjh`, 이승준 `lsj`
  - 번호는 각 팀원이 새 기능을 개발할 때마다 `01`, `02` 순서로 증가
- 기능 구현과 테스트 완료 후 Pull Request 작성
- 매주 고정된 요일에 PR 검토 및 `main` 통합
- 개별 커밋을 유지하는 Merge Commit 방식으로 병합 후 기능 브랜치 삭제
- 주요 오류의 원인과 해결 과정은 이슈 및 PR에 기록

커밋 메시지는 `타입: 한글 변경 내용` 형식으로 작성한다.
타입은 `feat`, `fix`, `docs`, `refactor`, `test`, `chore`를 사용한다.

```text
feat: 좌석 상태 전이 구현
fix: 예약 명령 중복 실행 방지
docs: 프로젝트 계획서 추가
```

## 산출물 및 테스트

- `docs/0_기본문서`: 설계지침서와 프로젝트 계획서·회의록·결과보고서 양식
- `docs/1_분석`: 요구사항 및 분석 자료
- `docs/2_설계`: UML 및 설계 관련 자료, `패턴-매핑.md`
- `docs/3_결과보고서`: 결과보고서·발표자료·시연 영상 URL
- `docs/4_회의록`: 주간 회의록
- `src/main/java`: Java 소스 코드
- `src/test/java`: JUnit 테스트 코드 작성 위치

주요 기능의 단위 테스트를 개발과 함께 작성하고, PR 전에 관련 테스트를 실행한다.
`mvn test`로 테스트를 실행한다.

## 로컬 실행 및 운영 설정

JDK 21로 `mvn package`를 실행한다. 데이터는 기본적으로 실행 디렉터리의 `data`에 저장되며, `-Dstudycafe.data.dir=...`로 변경할 수 있다. 아래처럼 별도 디렉터리에서 실행하면 시연 데이터를 분리할 수 있다. 관리자 최초 등록은 실행 환경의 `STUDYCAFE_ADMIN_ID`와 `STUDYCAFE_ADMIN_PASSWORD`로 설정한다. 회원은 시작 화면에서 가입한다.

```powershell
$studyCafeClasses = (Resolve-Path ./target/classes).Path
$studyCafeDemo = Join-Path ([IO.Path]::GetTempPath()) ("studycafe-demo-" + [Guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $studyCafeDemo | Out-Null
Push-Location $studyCafeDemo
try {
    java "-Dstudycafe.data.dir=." "-Dstudycafe.stock.initial=3" "-Dstudycafe.stock.threshold=2" -cp $studyCafeClasses cse.oom.team14.StudyCafeApp
} finally {
    Pop-Location
}
```

초기 재고를 지정하지 않은 상품은 기본 10개로 시작한다. 특정 상품은 `-Dstudycafe.stock.LATTE=5`처럼 지정할 수 있다. 이미 저장된 상품 재고가 초기값보다 우선한다. 부족 알림 기준의 기본값은 2개다. 데이터 폴더에는 좌석·예약·사용자·주문·재고·알림이 한 저장본(`generation-*`)으로 기록된다.

좌석 유형(오픈석·포커스룸·스터디룸·회의실·라운지석·전화부스)은 최초 실행 시 만들어지는 1–3층 46석 기본 배치에 반영된다. 기존 기본 `Seat` 직렬화 데이터는 새 추상 Product 구조와 호환되지 않으므로 `data/generation-*`를 비우고 새로 시작한다. 데이터 경로는 신뢰할 수 있는 로컬 폴더를 사용한다. 카페 이름과 시간대는 각각 `-Dstudycafe.name`, `-Dstudycafe.zone`으로 바꿀 수 있다.
