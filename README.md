# 무인 스터디카페 좌석 예약 시스템

객체지향모델링 수업의 디자인 패턴 학습을 위한 Java Swing 기반 무인 스터디카페 프로젝트이다. 비회원·회원이 좌석을 조회하고 예약·입실·퇴실하며, 음료를 주문·결제한다.

현재 프로젝트 초기 구성 단계이며, 아래 기능과 디자인 패턴을 구현한다.

## 현재 구현 상태

좌석 상태 전이, 명령 기록·되돌리기, 요금 정책 교체, 예약 기록 저장, 파일 저장을 구현했다. 좌석 예약 시 선택한 이용 시간에 따라 요금이 계산되고 선택한 요금 정책(시간제·심야할인·정액권)에 따라 금액이 달라진다. 예약과 예약 기록은 하나의 명령으로 묶여 함께 실행되고 함께 되돌려진다.

## 주요 기능

- 좌석 현황 조회 (빈좌석·예약·사용중·외출·퇴실정리중)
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
| Command | `booking.command` — 예약·취소·주문 명령 실행·기록·되돌리기, `MacroCommand`로 묶기 |
| Observer | `booking.command.CommandListener` — 명령 실행·되돌리기 알림 |
| Strategy | `pricing` — 시간제·정액권 요금 계산 |
| Decorator | `pricing.NightDiscountDecorator` — 심야 할인 정책 |
| Factory Method | 회원·좌석 생성 절차 (예정) |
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

## Contributors

| 이름 | 담당 |
| --- | --- |
| 류동엽 (20223154) | 팀장, 좌석 상태·좌석 구조 |
| 강동우 (20223080) | 예약 명령·음료 옵션 |
| 권준한 (20223073) | 요금 정책·알림 |
| 이승준 (20213002) | 파일 저장·시험 |
