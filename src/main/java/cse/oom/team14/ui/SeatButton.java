package cse.oom.team14.ui;

import cse.oom.team14.seat.model.Seat;
import javax.swing.JButton;

public class SeatButton extends JButton {
    private final Seat seat;

    public SeatButton(Seat seat) {
        this.seat = seat;
        setOpaque(true);
        setFocusPainted(false);
        refresh();
    }

    public void refresh() {
        setBackground(SeatPalette.of(seat.getState()));
        setText(seat.getDisplayName() + " " + seat.getTypeName() + " (" + seat.getStateName() + ")");
        setToolTipText(seat.toString());
    }
}
