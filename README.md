# Unmanned StudyCafe Seat Reservation

무인 스터디카페 좌석 예약 시스템이다. Swing 화면에서 좌석 예약·입실·퇴실을 다룬다.

## 환경

- Java 21 / Swing / NetBeans / Maven / JUnit 5
- DB 없이 `data/seats.dat` 파일로 저장한다

## 구현된 패턴

| 패턴 | 위치 |
| --- | --- |
| Singleton | `common.singleton.DataManager` |
| State | `seat.state.SeatState`, `Seat` |
| Command | `booking.command` |

## 실행

```
mvn test
```

## 팀

| 이름 | 학번 |
| --- | --- |
| 류동엽 | 20223154 |
| 강동우 | 20223080 |
| 권준한 | 20223073 |
| 이승준 | 20213002 |
