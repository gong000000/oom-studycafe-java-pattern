package cse.oom.team14.ui;

import cse.oom.team14.seat.model.Seat;
import javax.swing.JButton;

/** 좌석 상태를 색상과 텍스트로 표시하는 버튼이다. */
public class SeatButton extends JButton {
    private final Seat seat;

    public SeatButton(Seat seat) {
        if (seat == null) throw new IllegalArgumentException("좌석이 필요합니다.");
        this.seat = seat;
        setOpaque(true);
        setFocusPainted(false);
        refresh();
    }

    public void refresh() {
        setBackground(SeatPalette.of(seat.getStatus()));
        setText(seat.getDisplayName() + " " + seat.getTypeName() + seat.getCapacity() + "인 (" + seat.getStateName() + ")");
        setToolTipText(seat.toString());
    }
}
