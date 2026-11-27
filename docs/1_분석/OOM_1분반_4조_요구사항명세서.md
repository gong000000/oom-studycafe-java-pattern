# OOM 1분반 4조 요구사항 명세서

## 1. 문서 개요

- 대상 시스템: 무인 스터디카페 좌석 예약·이용·음료 주문·결제·알림·매출 관리 Java Swing 시스템
- 문서 유형: 분석 문서(현재 구현 기준 요구사항 정리)
- 작성 기준: `OOM_1분반_4조_계획서.hwp`, `요구사항 작성법.txt`, 프로젝트 `README.md`, `docs/2_설계`, `src/main`, `src/test`, `docs/3_결과보고서`
- 관련 문서:
  - `OOM_1분반_4조_유스케이스명세서.md`
  - `OOM_1분반_4조_유스케이스.puml` (설계에서 분석 문서로 복사)
  - `../2_설계/OOM_1분반_4조_다이어그램.md`
  - `../3_결과보고서/OOM_1분반_4조_결과보고서.hwpx`

## 2. 용어

| 용어 | 설명 |
| --- | --- |
| 회원 | 좌석 예약·이용·음료 주문·결제·알림 조회를 사용하는 일반 사용자 |
| 관리자 | 예약·주문·재고·환불·좌석 초기화·매출·전체 알림을 관리하는 운영자 |
| 좌석 | 1–3층 46석 기본 배치, 시험기간 48석 옵션, 좌석 유형별 요금·예약 제한이 다른 객체 |
| 좌석 유형 | 오픈석, 포커스룸, 스터디룸, 회의실, 라운지석, 전화부스 |
| 예약 | 회원이 좌석과 이용 시간을 선택하고 요금을 확인한 뒤 만드는 이용 약속 |
| 이용 상태 | 빈좌석, 예약, 사용중, 외출, 퇴실정리중 등 좌석 상태. 주문 상태는 접수→제조 중→제조 완료→수령 완료→취소 |
| 음료 | 커피·차·에이드·병음료 10종과 옵션(모니터, 무소음 키보드, 음료 무제한) |
| 결제 수단 | 카드, 현금, 포인트. 외부 PG 실제 연동 없이 승인은 시뮬레이션 |
| 정액권 | 4·8·12주 정액권 상품, 예약 시 1회 차감·취소 시 복원, 할인 체인과 독립 |
| 포인트 | 신규 회원 환영 포인트 10,000원, 카드·현금 충전 상품, 충전 취소 시 회수·환불 |
| 운영 스냅샷 | 좌석·회원·주문·예약·알림·재고·결제·정액권·이력을 함께 저장하는 `OperationalSnapshot` |

## 3. 액터와 범위

액터:

- 회원
- 관리자
- 시스템 스케줄러(저장·복원, 시간 기반 알림 평가)

포함 범위:

- 좌석 현황 조회, 필터·검색, 예약·취소·연장, 입실·퇴실·외출·복귀, 정리·초기화
- 요금 계산(시간제 + 심야·주말·해피아워 할인 + 좌석 추가 요금 + 정액권/정액권 사용)
- 음료 주문·옵션·제조/수령/취소, 재고 차감·복원·저재고 알림
- 청구서 계산, 카드·현금·포인트 결제, 영수증, 부분·전액 환불, 퇴실 후 미결제 좌석 요금 청구
- 정액권 구매·사용·복원, 포인트 충전·취소·사용
- 예약·결제 내역, 알림 조회·삭제, 관리자 운영, 일별·월별·수단별·음료별·좌석 이용률 매출 통계
- 명령 기록·되돌리기, 트랜잭션 롤백, 원자 파일 저장·복원

제외 범위:

- 실제 외부 PG/카드사/은행 연동, 실제 결제 승인
- 물리 출입 통제, 실제 청소 로봇 제어
- 클라우드 서버·다중 테넌트 운영(현재는 로컬 Java Swing + 로컬 파일 저장)

## 4. 기능 요구사항

| ID | 요구사항 | 근거/출처 |
| --- | --- | --- |
| FR-01 | 시스템은 회원가입·로그인·로그아웃을 지원하고 관리자 계정을 운영해야 한다. | `README`, `01-actors-usecase.puml`, `MemberRegistry`, `StudyCafeApp.provisionAdministrator` |
| FR-02 | 시스템은 회원 본인 정보와 포인트를 조회할 수 있어야 한다. | `Member`, `PaymentPanel`, `README` |
| FR-03 | 시스템은 기본 1–3층 46석과 좌석 유형별 수용 인원·추가 요금·예약 가능 시간을 제공해야 한다. | `SeatLayout.standard`, `README`, 좌석 클래스 |
| FR-04 | 시험기간 프리셋 `-Dstudycafe.setup=exam` 사용 시 포커스룸 강화 48석 배치·시험기간 요금·기본 재고·할인 정책을 적용해야 한다. | `CafeSetups`, `SeatLayout.exam`, `README` |
| FR-05 | 좌석 현황은 층·Zone 트리로 집계하고 층·상태 필터, 이름 검색, 상태별 버튼 활성화를 지원해야 한다. | `SeatComposite`, `SeatBoardPanel`, `README` |
| FR-06 | 예약 시 선택한 이용 시간과 좌석 유형에 따라 예약 가능 시간·요금을 검증하고 계산해야 한다. | `ReservationPolicy`, `PricingService`, `BookingService` |
| FR-07 | 회의실은 2–6시간, 포커스룸·스터디룸은 최대 6시간, 라운지석은 2–4시간, 전화부스는 최대 2시간만 예약할 수 있어야 한다. | `Seat` 구현 클래스, `README` |
| FR-08 | 예약 취소·연장, 관리자 강제 취소·연장을 지원하고 동일 좌석 예약은 좌석별 잠금으로 직렬화해야 한다. | `BookingCommands`, `ReservationLocks`, `ReservationPolicy` |
| FR-09 | 입실·퇴실·외출·복귀, 좌석 정리·준비, 전체 초기화를 상태 전이로 처리해야 한다. | `SeatState`, `CleanCommand`, `Reset*Command` |
| FR-10 | 요금은 시간제 전략 위에 심야·주말·해피아워 할인 Decorator를 겹치고, 좌석 추가 요금은 할인 대상이 아닌 최외곽에서 더해야 한다. | `HourlyStrategy`, `DiscountDecorator`, `PricingService`, `README` |
| FR-11 | 회의실/포커스룸/스터디룸/라운지석/전화부스 등 좌석 유형별 기본 요금·추가 요금을 반영해야 한다. | `PriceList`, `SeatSurchargePolicy`, `PricingService` |
| FR-12 | 정액권은 고정가 상품이며 할인 체인 밖에서 처리하고, 보유 정액권 사용 시 0원 견적과 1회 차감·취소/초기화 시 복원을 적용해야 한다. | `PeriodPassStrategy`, `PassRedemptionStrategy`, `PeriodPassBook`, `RestorePeriodPassCommand` |
| FR-13 | 4·8·12주 정액권을 구매·회원 등록하고 상품 결제와 정액권 등록을 하나의 명령으로 처리해야 한다. | `PeriodPassService`, `PeriodPassBook`, `README` |
| FR-14 | 음료 10종을 주문하고 수량·옵션을 선택할 수 있어야 하며, 음료 무제한 옵션은 요금 추가 및 재고 처리와 별도로 적용해야 한다. | `Drink`, `OrderOption`, `OrderService`, `README` |
| FR-15 | 주문 상태는 접수→제조 중→제조 완료→수령 완료, 접수→취소 전이를 따르고 취소 시 재고를 복원해야 한다. | `OrderState`, `OrderCommands`, `StockService` |
| FR-16 | 재고 차감·복원을 주문/취소와 함께 처리하고 재고 부족 시 주문을 거부·정리하며 관리자 저재고 알림을 생성해야 한다. | `StockService`, `Inventory`, `LowStockRule`, `README` |
| FR-17 | 관리자는 주문 상태를 변경·취소하고 재고를 조정할 수 있어야 하며 재고 변경도 Command로 기록·되돌리기 해야 한다. | `OrderCommands`, `StockService`, `AdjustStockCommand`, `README` |
| FR-18 | 청구서는 활성 예약, `CHECKED_OUT` 이력, 미결제 음료, 할인, 좌석 추가 요금, 정액권 사용을 반영해야 한다. | `BillCalculator`, `Bill`, `ReservationHistoryBook` |
| FR-19 | 결제 수단은 카드·현금·포인트이며 같은 계약(`PaymentProcessor.pay`)으로 처리해야 한다. | `PaymentProcessor`, `CardPaymentProcessor`, `CashPaymentProcessor`, `PointPaymentProcessor` |
| FR-20 | 현금 결제는 받은 현금이 부족하면 거부하고 초과 금액은 실제 결제액만 남기며 거스름돈을 표시해야 한다. | `CashPaymentProcessor`, `PaymentPanel`, `README` |
| FR-21 | 결제 성공 시 `PaymentReceipt`로 결제와 `Bill` 스냅샷을 함께 반환하고 영수증(결제번호·회원·시각·수단·항목·합계·현금 수령/거스름돈)을 표시해야 한다. | `PaymentService.payWithReceipt`, `PaymentReceipt`, `PaymentPanel` |
| FR-22 | 중복 결제를 방지하고 결제 실패/저장 실패 시 영수증을 표시하지 않으며 메모리 상태를 롤백해야 한다. | `PaymentBook`, `PayCommand`, `CommandTransaction`, `README` |
| FR-23 | 관리자는 부분·전액 환불을 처리하고 환불 취소 시 `PaymentProcessor.restore()`로 원결제를 복원해야 한다. | `RefundCommand`, `PaymentService`, `README` |
| FR-24 | 퇴실 후 `CHECKED_OUT` 이력을 기준으로 미결제 좌석 요금을 한 번만 청구해야 한다. | `BillCalculator`, `ReservationHistoryEntry`, `README` |
| FR-25 | 신규 회원 환영 포인트 10,000원, 포인트 충전 상품(카드·현금), 충전 취소 시 포인트 회수와 원결제 수단 환불을 지원해야 한다. | `PointChargeService`, `AddPointsCommand`, `README` |
| FR-26 | 회원 본인 예약·결제 내역, 관리자 전체 예약·내역 조회, 상태 변경 알림을 제공해야 한다. | `ReservationHistoryBook`, `PaymentBook`, `SalesService`, `README` |
| FR-27 | 예약 완료, 입실 가능, 퇴실 10분 전 예정, 좌석 준비 완료, 저재고, 관리자 전체 알림을 제공해야 한다. | `NotificationCoordinator`, `*Rule`, `README` |
| FR-28 | 알림은 계정별 알림함에 저장하고 조회·삭제·삭제 재표시 방지·로그아웃/재시작 후 조회·회원/관리자 분리를 지원해야 한다. | `NotificationInbox`, `NotificationStore`, `CafeSession`, `README` |
| FR-29 | 시간 기반 알림은 1초 주기로 평가하고 저장 성공 후 알림을 갱신·발행해야 한다. | `StudyCafeApp.scheduleNotifications`, `NotificationCoordinator.notifyDue`, `01-actors-usecase.puml` |
| FR-30 | 관리자는 전체 예약·알림·재고·주문·환불·매출을 조회·관리할 수 있어야 한다. | `SalesService`, `PaymentPanel`, `README`, `01-actors-usecase.puml` |
| FR-31 | 매출 통계는 일별·월별, 결제 수단별, 음료별 판매, 좌석 이용률, 환불을 함께 반영해야 한다. | `SalesService`, `README` |
| FR-32 | 운영 상태는 `OperationalSnapshot`으로 묶어 로컬 `data/generation-*`에 원자 저장하고 재시작 후 복원해야 한다. | `FileDataStore`, `CafeSession`, `README` |
| FR-33 | 저장된 과거 스냅샷에 없는 파일/필드는 빈 목록으로 읽어 호환성을 유지해야 한다. | `FileDataStore`, `README` |
| FR-34 | 명령은 실행 전 검증, 실행·저장·이력·통지·발행 순서, 되돌리기, Macro 보상, 저장 실패 롤백을 지원해야 한다. | `CommandTransaction`, `MacroCommand`, `CommitHook`, `README` |
| FR-35 | 동시 실행 충돌은 `StaleRevisionException`으로 감지하고 저장 실패 시 이전 generation을 보존해야 한다. | `FileDataStore`, `StaleRevisionException`, `docs/2_설계` |

## 5. 비기능 요구사항

| ID | 요구사항 | 근거/출처 |
| --- | --- | --- |
| NFR-01 | Java 21 + Swing + Maven/NetBeans 환경에서 빌드·실행해야 한다. | `pom.xml`, `README` |
| NFR-02 | 런타임 데이터는 로컬 `data`에 저장하고 제출 산출물에 `*.dat`, `*.log`, `generation-*`, `.operational.lock`, `.pending-*`를 포함하지 않아야 한다. | `.gitignore`, `FileDataStore`, 제출용 ZIP |
| NFR-03 | 빈 `data` 폴더에서도 시작 가능해야 하며 필요 시 `data` 디렉터리를 생성하고 최초 저장 시 `generation-1`을 만들어야 한다. | `FileDataStore.createDirectories`, `CafeSession.open`, 실행 스모크 테스트 |
| NFR-04 | 화면 문구·오류 메시지·알림은 현재 구현 기준 한국어를 유지해야 한다. | `src/main`, 결과보고서 |
| NFR-05 | `mvn clean verify` 기준 main 218개 + test 62개, JUnit 411개 테스트가 통과해야 한다(실패/오류/스킵 0). | `pom.xml`, `README`, NetBeans 테스트 결과 `411`, `mvn clean verify` 검증 |
| NFR-06 | Command 단위 원자 트랜잭션, 메모리 롤백, 저장 실패 보상, 중복 저장 정책 거부를 보장해야 한다. | `CommandTransaction`, `MacroCommand`, `README` |
| NFR-07 | 외부 PG 실제 연동 없이 결제 승인은 시뮬레이션하되 결제·환불 기록은 내부 상태로 정확히 보존해야 한다. | `PaymentProcessor`, `PaymentService`, `README` |
| NFR-08 | 클래스와 핵심 메서드에 간단한 역할 설명을 제공하고 디자인 패턴 적용을 코드/문서/테스트로 추적 가능하게 해야 한다. | `README`, `PatternContractTest`, 소스 주석 |
| NFR-09 | 설계 분석 산출물은 `docs/1_분석`, 상세 UML/패턴 설계는 `docs/2_설계`, 결과는 `docs/3_결과보고서`, 회의 기록은 `docs/4_회의록`에 둔다. | 프로젝트 폴더 구조 |

## 6. 요구사항 작성·추적 규칙

- 기능 요구사항은 `FR-xx`, 비기능 요구사항은 `NFR-xx` 번호로 추적한다.
- 문장은 주체(회원/관리자/시스템/스케줄러)를 명확히 쓰고 필수 요구는 `~해야 한다`로 표현한다. `요구사항 작성법.txt`의 EARS/한국어 규칙을 따른다.
- 근거 열은 기획서, 설계 문서, 패키지/클래스, 테스트, 결과보고서 중 확인 가능한 출처를 적는다.
- 외부 실제 연동, 물리 장치, 클라우드 운영처럼 현재 범위 밖인 내용은 `제외 범위`와 구분한다.
