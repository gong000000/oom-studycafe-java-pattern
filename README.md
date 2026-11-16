# 무인 스터디카페 좌석 예약 시스템

객체지향모델링 수업의 디자인 패턴 학습을 위한 Java Swing 기반 무인 스터디카페 프로젝트이다. 비회원·회원이 좌석을 조회하고 예약·입실·퇴실하며, 음료를 주문·결제한다.

## 현재 구현 상태

좌석 상태 전이, 명령 기록·되돌리기, 요금 정책 교체, 예약 기록 저장, 파일 저장을 구현했다. 좌석 예약 시 선택한 이용 시간에 따라 요금이 계산되고 선택한 요금 정책(시간제·심야할인·정액권)에 따라 금액이 달라진다. 예약과 예약 기록은 하나의 명령으로 묶여 함께 실행되고 함께 되돌려진다.

회원·관리자 로그인과 F-10 알림을 연결했다. 회원에게 예약 완료, 입실 가능, 이용 중 종료 10분 전 퇴실 예정, 청소를 마친 좌석의 준비 완료를 알린다. 좌석 준비 완료는 해당 좌석을 다음으로 예약한 회원에게 전달한다. 관리자는 음료 주문 후 재고가 기준 수량 이하일 때 알림을 받는다. 알림함은 로그아웃이나 프로그램 재시작 후에도 조회할 수 있다.

## 주요 기능

- 좌석 현황 조회 (빈좌석·예약·사용중·외출·퇴실정리중), 좌석 유형 표시 (포커스룸·스터디룸·오픈석)
- 좌석 예약·취소 및 입실·퇴실 처리, 예약 요금 계산
- 음료 주문 및 제조·수령 처리
- 요금 정책 선택과 결제
- 예약 내역 조회 및 상태 변경 알림
- `seats.dat`·`members.dat`·`orders.dat`·`reservations.dat` 파일 저장 및 단계별 재실행

## 개발 환경

- Java 21 / Swing
- NetBeans IDE / Maven
- JUnit 5 (Maven 단위 테스트)

## 적용 디자인 패턴

| 패턴 | 적용 대상 |
| --- | --- |
| Singleton | `common.singleton.DataManager` — 파일 저장소 단일 인스턴스 |
| State | `seat.state.SeatState`, `order.state.OrderState` — 좌석·주문 상태 전이 |
| Command | `common.command` — 명령 인프라·매크로. 도메인 명령은 `booking.command`와 `order.command` |
| Observer | `notification.ReservationSubject`와 회원·관리자 관찰자 — 업무 상태와 함께 저장된 알림을 수신자별로 전달 |
| Strategy | `pricing` — 시간제·정액권 요금 계산 |
| Decorator | `pricing.NightDiscountDecorator` — 심야 할인 정책 |
| Factory Method | `seat.model.SeatFactory` — 좌석 생성. `OpenSeatFactory`·`FocusRoomSeatFactory`·`StudyRoomSeatFactory`가 각각 오픈석(`Seat`)·`FocusRoomSeat`·`StudyRoomSeat`를 만들고, `StandardSeatFactory`가 이를 조합해 기본 배치를 구성 |
| Composite | 층·구역·좌석 계층 구성 (예정) |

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
- `docs/2_설계`: UML 및 설계 관련 자료
- `docs/3_회의록`: 주간 회의록
- `docs/4_보고서`: 프로젝트 계획서 및 결과보고서
- `src/main/java`: Java 소스 코드
- `src/test/java`: JUnit 테스트 코드 작성 위치

주요 기능의 단위 테스트를 개발과 함께 작성하고, PR 전에 관련 테스트를 실행한다.
`mvn test`로 테스트를 실행한다.

## 로컬 실행 및 운영 설정

JDK 21로 `mvn package`를 실행한다. 데이터는 실행 디렉터리의 `data`에 저장된다. 아래처럼 별도 디렉터리에서 실행하면 시연 데이터를 분리할 수 있다. 관리자 최초 등록은 실행 환경의 `STUDYCAFE_ADMIN_ID`와 `STUDYCAFE_ADMIN_PASSWORD`로 설정한다. 회원은 시작 화면에서 가입한다.

```powershell
$studyCafeClasses = (Resolve-Path ./target/classes).Path
$studyCafeDemo = Join-Path ([IO.Path]::GetTempPath()) ("studycafe-demo-" + [Guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $studyCafeDemo | Out-Null
Push-Location $studyCafeDemo
try {
    java "-Dstudycafe.stock.initial=3" "-Dstudycafe.stock.threshold=2" -cp $studyCafeClasses cse.oom.team14.StudyCafeApp
} finally {
    Pop-Location
}
```

초기 재고를 지정하지 않은 상품은 재고 0개로 처리한다. 특정 상품은 `-Dstudycafe.stock.LATTE=5`처럼 지정할 수 있다. 이미 저장된 상품 재고가 초기값보다 우선한다. 부족 알림 기준의 기본값은 2개다. 데이터 폴더에는 좌석·예약·사용자·주문·재고·알림 DAT 파일이 한 저장본으로 기록된다.

예약이 끝날 때까지 회원이 입실하지 않으면 관리자가 해당 예약을 취소해 좌석을 비운다. 이전 DAT의 주문과 회원 내역을 읽을 수 있다. 비밀번호가 없는 이전 회원 레코드는 인증할 수 없다. 데이터 경로는 신뢰할 수 있는 로컬 폴더를 사용한다.

좌석 유형(오픈석·포커스룸·스터디룸)은 최초 실행 시 만들어지는 기본 배치에 반영된다. 유형 도입 전에 저장된 `data`의 좌석은 모두 오픈석으로 표시되므로, 유형별 배치를 보려면 새 데이터 폴더에서 실행한다.
