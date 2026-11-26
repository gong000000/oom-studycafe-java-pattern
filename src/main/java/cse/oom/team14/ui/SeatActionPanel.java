package cse.oom.team14.ui;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.SeatOperation;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.ZoneId;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** 선택 좌석의 상태 작업과 Undo/Redo 버튼을 제공한다. */
final class SeatActionPanel extends JPanel {
    interface Actions {
        void reserve();
        void cancel();
        void extend();
        void checkIn();
        void goOut();
        void back();
        void checkOut();
        void clean();
        void undo();
        void redo();
        void save();
        void resetSeats();
    }

    private final BookingBar bookingBar;
    private final JLabel selected = new JLabel("좌석을 클릭하세요");
    private final JLabel reservation = new JLabel(" ");
    private final JLabel save = new JLabel(" ");
    private final JButton reserveButton;
    private final JButton checkInButton;
    private final JButton goOutButton;
    private final JButton backButton;
    private final JButton checkOutButton;
    private final JButton cancelButton;
    private final JButton extendButton;
    private final JButton cleanButton;
    private final JButton undoButton;
    private final JButton redoButton;
    private final JButton saveButton;
    private final JButton resetButton;
    private Seat seat;
    private boolean customer;
    private boolean manager;
    private boolean loggedIn;
    private boolean canUndo;
    private boolean canRedo;

    SeatActionPanel(PriceList prices, ZoneId zone, Actions actions, Consumer<Runnable> guard,
                     Runnable onSelectionChanged) {
        super(new BorderLayout(4, 4));
        if (prices == null) throw new IllegalArgumentException("prices must not be null");
        if (zone == null) throw new IllegalArgumentException("zone must not be null");
        if (actions == null) throw new IllegalArgumentException("actions must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        if (onSelectionChanged == null) throw new IllegalArgumentException("onSelectionChanged must not be null");
        this.bookingBar = new BookingBar(prices, zone, onSelectionChanged);
        setBorder(BorderFactory.createTitledBorder("선택한 좌석 작업"));
        selected.setFont(new Font("SansSerif", Font.BOLD, 14));

        JPanel selection = new JPanel(new GridLayout(0, 1));
        selection.add(selected);
        selection.add(reservation);
        JPanel north = new JPanel(new BorderLayout(8, 4));
        north.add(selection, BorderLayout.WEST);
        north.add(bookingBar, BorderLayout.EAST);
        add(north, BorderLayout.NORTH);

        JPanel seatActions = new JPanel(new GridLayout(1, 0, 6, 6));
        reserveButton = addAction(seatActions, "예약하기", actions::reserve, guard);
        checkInButton = addAction(seatActions, "입실하기", actions::checkIn, guard);
        goOutButton = addAction(seatActions, "외출하기", actions::goOut, guard);
        backButton = addAction(seatActions, "복귀하기", actions::back, guard);
        checkOutButton = addAction(seatActions, "퇴실하기", actions::checkOut, guard);
        cancelButton = addAction(seatActions, "예약취소", actions::cancel, guard);
        extendButton = addAction(seatActions, "연장", actions::extend, guard);
        cleanButton = addAction(seatActions, "청소완료", actions::clean, guard);

        JPanel globalActions = new JPanel(new GridLayout(1, 4, 6, 6));
        undoButton = addAction(globalActions, "되돌리기(Undo)", actions::undo, guard);
        redoButton = addAction(globalActions, "다시실행(Redo)", actions::redo, guard);
        saveButton = addAction(globalActions, "저장하기", actions::save, guard);
        resetButton = addAction(globalActions, "좌석 초기화", actions::resetSeats, guard);

        JPanel actionsPanel = new JPanel(new GridLayout(2, 1, 6, 6));
        actionsPanel.add(seatActions);
        actionsPanel.add(globalActions);
        add(actionsPanel, BorderLayout.CENTER);
        add(save, BorderLayout.SOUTH);
        refreshButtons();
    }

    BookingBar bookingBar() {
        return bookingBar;
    }

    void setMember(Member member) {
        manager = member != null && member.isAdmin();
        customer = member != null && !manager;
        loggedIn = member != null;
        canUndo = false;
        canRedo = false;
        bookingBar.setBookingEnabled(customer);
        refreshButtons();
    }

    void setSelected(String text, String reservationText, Seat selectedSeat) {
        selected.setText(text);
        reservation.setText(reservationText);
        seat = selectedSeat;
        refreshButtons();
    }

    void setSaveText(String text) {
        save.setText(text);
    }

    void setHistoryState(boolean canUndo, boolean canRedo) {
        this.canUndo = canUndo;
        this.canRedo = canRedo;
        refreshButtons();
    }

    void showQuote(String text) {
        bookingBar.showQuote(text);
    }

/** 선택 좌석 상태와 Undo/Redo 이력에 맞춰 버튼을 활성화한다. */
    private void refreshButtons() {
        reserveButton.setEnabled(customer && can(SeatOperation.RESERVE));
        checkInButton.setEnabled(customer && can(SeatOperation.CHECK_IN));
        goOutButton.setEnabled(customer && can(SeatOperation.GO_OUT));
        backButton.setEnabled(customer && can(SeatOperation.BACK));
        checkOutButton.setEnabled(customer && can(SeatOperation.CHECK_OUT));
        cancelButton.setEnabled(loggedIn && can(SeatOperation.CANCEL));
        extendButton.setEnabled(loggedIn && seat != null && seat.allowsExtension());
        cleanButton.setEnabled(manager && can(SeatOperation.CLEAN));
        undoButton.setEnabled(manager && canUndo);
        redoButton.setEnabled(manager && canRedo);
        saveButton.setEnabled(manager);
        resetButton.setEnabled(manager);
    }

    private boolean can(SeatOperation operation) {
        return seat != null && seat.can(operation);
    }

    private static JButton addAction(JPanel panel, String label, Runnable action, Consumer<Runnable> guard) {
        JButton button = new JButton(label);
        button.addActionListener(e -> guard.accept(action));
        panel.add(button);
        return button;
    }
}
