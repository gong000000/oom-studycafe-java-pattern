# 무인 스터디카페 좌석 예약 시스템

객체지향모델링 수업의 디자인 패턴 학습을 위한 Java Swing 기반 무인 스터디카페 프로젝트이다. 비회원·회원이 좌석을 조회하고 예약·입실·퇴실하며, 음료를 주문·결제한다.

## 현재 구현 상태

좌석 상태 전이, 명령 기록·되돌리기, 요금 정책 교체, 예약 기록 저장, 파일 저장을 구현했다. 좌석은 1~3층 38석(오픈석·포커스룸·스터디룸·회의실)으로 구성되고, 예약 시 선택한 이용 시간과 좌석 종류에 따라 요금이 계산된다. 요금은 시간제·정액권 전략 위에 심야·주말·해피아워 할인 Decorator를 겹쳐 적용한다. 예약과 예약 기록은 하나의 명령으로 묶여 함께 실행되고 함께 되돌려진다.

회원·관리자 로그인과 F-10 알림을 연결했다. 회원에게 예약 완료, 입실 가능, 이용 중 종료 10분 전 퇴실 예정, 청소를 마친 좌석의 준비 완료를 알린다. 좌석 준비 완료는 해당 좌석을 다음으로 예약한 회원에게 전달한다. 관리자는 음료 주문 후 재고가 기준 수량 이하일 때 알림을 받는다. 알림함은 로그아웃이나 프로그램 재시작 후에도 조회할 수 있고, 지운 알림은 다시 표시되지 않는다.

저장은 `OperationalSnapshot` 단위로 `data/generation-*`에 원자 기록된다. 좌석은 추상 Product `Seat`와 `OpenSeat`·`FocusRoomSeat`·`StudyRoomSeat`·`MeetingRoomSeat` ConcreteProduct로 저장된다. 기존 기본 `Seat` 직렬화 데이터는 새 구조에서 읽지 않으므로 새 데이터 폴더에서 시작한다.

- Java 파일: main 138개, test 41개
- 테스트: `mvn clean test` 기준 267개 통과
- 소스 주석: 0줄

## 주요 기능

- 좌석 현황 조회 (빈좌석·예약·사용중·외출·퇴실정리중), 좌석 유형·수용 인원 표시 (오픈석·포커스룸·스터디룸·회의실)
- 1~3층 38석 배치, 층·상태 필터와 이름 검색, 구역별 좌석 배치와 표시 수 요약
- 좌석 예약·취소·연장 및 입실·퇴실·외출·복귀 처리, 예약 요금 계산
- 음료 10종(커피·차·에이드·병음료) 주문·수량 및 제조·수령·취소 처리, 재고 차감·복원과 저재고 알림
- 관리자 재고 변경, 부족 재고 표시와 변경 결과 안내 (재고 변경도 Command로 기록·되돌리기)
- 요금 정책 선택과 결제 (시간제·정액권 + 심야·주말·해피아워 할인 Decorator)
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
| Singleton | `common.CafeConfig` — private 생성자 + Holder idiom으로 앱 설정(데이터 경로·초기 재고·저재고 기준·시간대·기본 배치·카페 이름)을 한 번만 읽는다. `DataStoreRegistry`는 경로별 `DataStore`와 잠금을 공유하는 일반 DI 컴포넌트이며, 전역 싱글턴이 아니라 `StudyCafeApp` 조립 지점에서 생성한다 |
| State | `seat.state.SeatState`, `order.state.OrderState` — Context는 `state = state.전이()` 위임만 하며 분기 없음. 상태별 라벨·알림 종류·연장 가능 여부는 `SeatStatus`/`OrderStatus`가 답하고, `reset()`은 상태 전이가 아니라 Context의 관리자 연산으로 분리했다. `Seat.Snapshot`·`Order.Snapshot`은 `StatusSnapshot`을 공유하는 private 생성자 Memento라 임의 상태 주입이 컴파일 불가 |
| Command | `core.command` — `Command`·`AbstractCommand`·`SnapshotCommand`(Template Method)·`CommandManager`(Invoker)·`MacroCommand`. `CommandBus`를 `CommandExecutor`·`CommandHistoryControl`·`CommandEvents`로 분리해 서비스는 실행 계약만 의존한다. 저장 트랜잭션은 `CommitHook`·`CommitGuard`, 이력은 `CommandHistory`, 통지는 `CommandNotifier`로 분리. 좌석·예약·주문 조립은 `SeatCommands`·`BookingCommands`·`OrderCommands`가 담당하고, `StockService`/`AdjustStockCommand`로 재고를 조정한다. `TimeGuardedCommand`와 `validateUndo/validateRedo`로 만료된 redo·undo를 거부 |
| Observer | `notification.NotificationSubject` + `NotificationObserver` + `NotificationRegistry` + `Subscription` + `Recipient`(Member/Admin) — 구독 해제 `Subscription`, 독립 핸들, 옵저버 예외 격리. `Notification`이 `Recipient`를 직접 보유해 `memberId == null` 관례를 제거했고, `NotificationInbox`가 알림함과 지운 알림 tombstone을 캡슐화한다. `NotificationService`는 `notification` 패키지에 있고, `NotificationPublisher`로 발행 측이 구체 Subject에 의존하지 않는다. `CommandListener` + `CommandFileLogger`는 명령 생명주기용 별도 Observer로 조립 지점에서 연결한다 |
| Strategy | `pricing` — `PricingStrategy.supports(TicketSelection)`로 `PricingService`가 적용 가능한 전략을 찾고, 정확히 하나만 매칭되도록 검증한다. `TicketSelection`은 sealed 계층이라 이용권 타입이 닫혀 있고, `HourlyStrategy`·`PeriodPassStrategy`는 `TicketTypeStrategy`를 상속해 계산 규칙만 구현한다. `PricingService`가 좌석 추가 요금을 한 번만 더한다 |
| Decorator | `pricing.TimeDiscountDecorator` — `PricingStrategy`를 감싸 같은 계약을 유지하며, `DiscountPolicy`를 구현한 `NightPricingPolicy`·`WeekendPricingPolicy`·`HappyHourPricingPolicy`를 조합한다. `PricingQuote.discounted()`가 할인 계산과 정책 이름 합성을 담당해 데코레이터를 여러 겹 쌓아도 기반 전략은 그대로 유지된다 |
| Factory Method | `seat.model.SeatFactory` — 추상 Product `Seat`를 `OpenSeat`·`FocusRoomSeat`·`StudyRoomSeat`·`MeetingRoomSeat`가 구현한다. 좌석 생성자는 패키지 내부에 두고, 각 팩토리는 private 생성자와 `INSTANCE`를 사용한다. 기본 배치는 `SeatLayout.standard()`에서 1~3층 38석으로 관리한다 |
| Template Method | `core.command.AbstractCommand`·`SnapshotCommand`, `SeatFactory.createSeats`, `TicketTypeStrategy` — 실행 골격과 검증 흐름은 상위 타입이 고정하고 구체 동작만 하위 타입이 구현한다 |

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

좌석 유형(오픈석·포커스룸·스터디룸·회의실)은 최초 실행 시 만들어지는 1~3층 38석 기본 배치에 반영된다. 기존 기본 `Seat` 직렬화 데이터는 새 추상 Product 구조와 호환되지 않으므로 `data/generation-*`를 비우고 새로 시작한다. 데이터 경로는 신뢰할 수 있는 로컬 폴더를 사용한다. 카페 이름과 시간대는 각각 `-Dstudycafe.name`, `-Dstudycafe.zone`으로 바꿀 수 있다.
