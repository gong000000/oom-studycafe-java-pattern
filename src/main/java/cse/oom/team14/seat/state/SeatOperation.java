package cse.oom.team14.seat.state;

import cse.oom.team14.core.state.StateOperation;

/** 좌석 상태 전이 연산을 정의한다. */
public enum SeatOperation implements StateOperation {
    RESERVE("예약"),
    CANCEL("예약 취소"),
    CHECK_IN("입실"),
    CHECK_OUT("퇴실"),
    GO_OUT("외출"),
    BACK("복귀"),
    CLEAN("청소 완료 처리"),
    RESET("초기화");

    private final String label;

    SeatOperation(String label) {
        this.label = label;
    }

    public String label() { return label; }
}
