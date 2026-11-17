# 무인 스터디카페 좌석 예약 시스템

객체지향모델링 수업의 디자인 패턴 학습을 위한 Java Swing 기반 무인 스터디카페 프로젝트이다. 비회원·회원이 좌석을 조회하고 예약·입실·퇴실하며, 음료를 주문·결제한다.

## 현재 구현 상태

좌석 상태 전이, 명령 기록·되돌리기, 요금 정책 교체, 예약 기록 저장, 파일 저장을 구현했다. 좌석 예약 시 선택한 이용 시간과 좌석 종류에 따라 요금이 계산되고 선택한 요금 정책(시간제·심야할인·정액권)에 따라 금액이 달라진다. 예약과 예약 기록은 하나의 명령으로 묶여 함께 실행되고 함께 되돌려진다.

회원·관리자 로그인과 F-10 알림을 연결했다. 회원에게 예약 완료, 입실 가능, 이용 중 종료 10분 전 퇴실 예정, 청소를 마친 좌석의 준비 완료를 알린다. 좌석 준비 완료는 해당 좌석을 다음으로 예약한 회원에게 전달한다. 관리자는 음료 주문 후 재고가 기준 수량 이하일 때 알림을 받는다. 알림함은 로그아웃이나 프로그램 재시작 후에도 조회할 수 있다.

저장은 `OperationalSnapshot` 단위로 `data/generation-*`에 원자 기록된다. PR #11 머지 커밋(`6c8feaa`)까지의 `main`에서 기본 `Seat`로 저장한 좌석은 번호와 상태를 유지한 채 `OpenSeat`로 복원된다. 포커스룸과 스터디룸은 저장된 유형으로 복원된다.

- Java 파일: main 126개, test 38개
- 테스트: `mvn clean test` 기준 250개 통과
- 소스 주석: 0줄

## 주요 기능

- 좌석 현황 조회 (빈좌석·예약·사용중·외출·퇴실정리중), 좌석 유형·수용 인원 표시 (포커스룸·스터디룸·오픈석)
- 좌석 상태 필터·이름 검색, 구역별 좌석 배치와 표시 수 요약
- 좌석 예약·취소·연장 및 입실·퇴실·외출·복귀 처리, 예약 요금 계산
- 음료 주문·수량 및 제조·수령·취소 처리, 재고 차감·복원과 저재고 알림
- 관리자 재고 변경, 부족 재고 표시와 변경 결과 안내 (재고 변경도 Command로 기록·되돌리기)
- 요금 정책 선택과 결제 (시간제·정액권 + 심야 할인 Decorator)
- 예약 내역 조회 및 상태 변경 알림 (예약 완료·입실 가능·퇴실 예정·좌석 준비·재고 부족)
- 로그인 계정별 알림함 조회·알림 지우기, 관리자 전체 알림과 회원 본인 알림 분리
- 파일 저장과 명령 단위 트랜잭션 (실패 시 메모리 상태 롤백, 중복 저장 정책 거부)

## 개발 환경

- Java 21 / Swing
- NetBeans IDE / Maven
- JUnit 5 (Maven 단위 테스트)

## 적용 디자인 패턴

| 패턴 | 적용 대상 |
| --- | --- |
| Singleton | `common.DataManager` — private 생성자 + Holder idiom으로 유일한 관리자 인스턴스를 만들고, 경로별 `DataStore` 캐시와 데이터 디렉터리 잠금을 관리한다. `FileDataStore`는 잠금을 생성자로 주입받아 `DataManager`에 역으로 의존하지 않는다. 경로는 `-Dstudycafe.data.dir`로 지정하고 기본값은 `data` |
| State | `seat.state.SeatState`, `order.state.OrderState` — Context는 `state = state.전이()` 위임만 하며 분기 없음. `Seat.Snapshot`·`Order.Snapshot`은 `StatusSnapshot`을 공유하는 private 생성자 Memento라 임의 상태 주입이 컴파일 불가. `allowsExtension()`·`dueNotice()`·`isEmpty()`·`holdsStock()`·`isReceived()`로 상태별 판단을 상태가 직접 답한다 |
| Command | `common.command` — `Command`·`AbstractCommand`·`SnapshotCommand`(Template Method)·`CommandManager`(Invoker)·`MacroCommand`, `CommandBus` 인터페이스로 `BookingService`·`OrderService`·`StudyCafeFrame`이 계약에 의존. 저장 트랜잭션은 `CommitHook`·`CommitGuard`, 이력은 `CommandHistory`, 통지는 `CommandNotifier`로 분리. 좌석 전이는 `SeatCommands` + `SeatTransitionCommand`, 주문 전이는 `OrderCommands` + `OrderTransitionCommand`, 재고는 `StockService` + `AdjustStockCommand`, 전체 초기화는 `SeatCommands.resetAll` + `ClearReservationsCommand` 조합. `TimeGuardedCommand`와 `validateUndo/validateRedo`로 만료된 redo·undo를 거부 |
| Observer | `notification.NotificationSubject` + `NotificationObserver` + `NotificationRegistry` + `Subscription` + `Recipient`(Member/Admin) — 구독 해제 `Subscription`, 독립 핸들, 옵저버 예외 격리, 알림 payload를 UI 라벨에 표시. `Notification.isForAdmin()`과 `recipient()`로 수신자를 타입으로 표현하고, 관리자 구독에 null을 쓰지 않는다. `NotificationPublisher`로 발행 측이 구체 Subject에 의존하지 않는다. `common.command.CommandListener` + `CommandFileLogger`는 `StudyCafeApp` 조립 지점에서 연결하고, `StudyCafeFrame`은 종료 시 `Subscription.close()`로 해제 |
| Strategy | `pricing` — `PricingStrategy`의 `ticketType()` 맵으로 `PricingService`가 exact 전략을 선택하고, `TicketSelection`은 sealed 계층이라 이용권 타입이 닫혀 있다. `HourlyStrategy`·`PeriodPassStrategy`는 `TicketTypeStrategy`를 상속해 계산 규칙만 구현. `PricingService`가 좌석 추가 요금을 한 번만 더하고, `NightDiscountDecorator`는 `id()`·`ticketType()`을 위임하고 `displayName()`은 기반 이름에 `+ 심야할인`을 합성한다 |
| Factory Method | `seat.model.SeatFactory` — 각 팩토리는 `Seat`를 기반으로 `OpenSeat`·`FocusRoomSeat`·`StudyRoomSeat`를 생성한다. 좌석 생성자는 패키지 내부에 두고, 각 팩토리는 private 생성자와 `INSTANCE`를 사용한다. 기본 배치는 `SeatLayout.standard()`에서 관리한다. |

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

- `docs/1_분석`: 요구사항 및 분석 자료
- `docs/2_설계`: UML 및 설계 관련 자료, `패턴-매핑.md`
- `docs/3_회의록`: 주간 회의록
- `docs/4_보고서`: 프로젝트 계획서 및 결과보고서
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

초기 재고를 지정하지 않은 상품은 재고 0개로 처리한다. 특정 상품은 `-Dstudycafe.stock.LATTE=5`처럼 지정할 수 있다. 이미 저장된 상품 재고가 초기값보다 우선한다. 부족 알림 기준의 기본값은 2개다. 데이터 폴더에는 좌석·예약·사용자·주문·재고·알림이 한 저장본(`generation-*`)으로 기록된다.

예약이 끝날 때까지 회원이 입실하지 않으면 관리자가 해당 예약을 취소해 좌석을 비운다. PR #11까지의 `main`에서 저장한 좌석이 사용중·외출 상태인데 예약 기록이 없으면, 관리자가 해당 좌석을 선택해 `#11 좌석 퇴실`과 `청소완료`를 차례로 실행한다. 다른 좌석의 예약은 유지된다.

PR #11까지의 `main`에서 저장한 회원 정보에 비밀번호가 없으면, 관리자가 본인 확인 후 `기존 회원 활성화`를 열어 복구한다. 회원이 새 비밀번호를 설정하고 기존 ID로 로그인하면 자신의 예약과 알림을 이어서 이용할 수 있다. 데이터 경로는 신뢰할 수 있는 로컬 폴더를 사용한다.

좌석 유형(오픈석·포커스룸·스터디룸)은 최초 실행 시 만들어지는 기본 배치에 반영된다. PR #11까지의 `main`에서 저장한 좌석에 유형 정보가 없으면 해당 좌석은 원래 상태를 유지한 채 오픈석으로 복원된다.
