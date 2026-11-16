package cse.oom.team14.ui;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.pricing.PriceList;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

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
        void recoverLegacySeat();
        void undo();
        void redo();
        void save();
        void resetSeats();
    }

    private final BookingBar bookingBar;
    private final JLabel selected = new JLabel("좌석을 클릭하세요");
    private final JLabel reservation = new JLabel(" ");
    private final JLabel save = new JLabel(" ");
    private final List<JButton> memberActions = new ArrayList<>();
    private final List<JButton> managerActions = new ArrayList<>();
    private final List<JButton> loginActions = new ArrayList<>();

    SeatActionPanel(PriceList prices, Actions actions, Consumer<Runnable> guard, Runnable onSelectionChanged) {
        super(new BorderLayout(4, 4));
        if (prices == null) throw new IllegalArgumentException("prices must not be null");
        if (actions == null) throw new IllegalArgumentException("actions must not be null");
        if (guard == null) throw new IllegalArgumentException("guard must not be null");
        if (onSelectionChanged == null) throw new IllegalArgumentException("onSelectionChanged must not be null");
        this.bookingBar = new BookingBar(prices, onSelectionChanged);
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
        addAction(seatActions, memberActions, "예약하기", actions::reserve, guard);
        addAction(seatActions, memberActions, "입실하기", actions::checkIn, guard);
        addAction(seatActions, memberActions, "외출하기", actions::goOut, guard);
        addAction(seatActions, memberActions, "복귀하기", actions::back, guard);
        addAction(seatActions, memberActions, "퇴실하기", actions::checkOut, guard);
        addAction(seatActions, loginActions, "예약취소", actions::cancel, guard);
        addAction(seatActions, loginActions, "연장", actions::extend, guard);
        addAction(seatActions, managerActions, "청소완료", actions::clean, guard);

        JPanel globalActions = new JPanel(new GridLayout(1, 0, 6, 6));
        addAction(globalActions, loginActions, "되돌리기(Undo)", actions::undo, guard);
        addAction(globalActions, loginActions, "다시실행(Redo)", actions::redo, guard);
        addAction(globalActions, managerActions, "저장하기", actions::save, guard);
        addAction(globalActions, managerActions, "구버전 좌석 퇴실", actions::recoverLegacySeat, guard);
        addAction(globalActions, managerActions, "좌석 초기화", actions::resetSeats, guard);

        JPanel actionsPanel = new JPanel(new GridLayout(2, 1, 6, 6));
        actionsPanel.add(seatActions);
        actionsPanel.add(globalActions);
        add(actionsPanel, BorderLayout.CENTER);
        add(save, BorderLayout.SOUTH);
    }

    BookingBar bookingBar() {
        return bookingBar;
    }

    void setMember(Member member) {
        boolean manager = member != null && member.isAdmin();
        boolean customer = member != null && !manager;
        setEnabled(memberActions, customer);
        setEnabled(managerActions, manager);
        setEnabled(loginActions, member != null);
        bookingBar.setBookingEnabled(customer);
    }

    void setSelected(String text, String reservationText) {
        selected.setText(text);
        reservation.setText(reservationText);
    }

    void setSaveText(String text) {
        save.setText(text);
    }

    void showQuote(String text) {
        bookingBar.showQuote(text);
    }

    private static void addAction(JPanel panel, List<JButton> actions, String label,
                                  Runnable action, Consumer<Runnable> guard) {
        JButton button = new JButton(label);
        button.addActionListener(e -> guard.accept(action));
        panel.add(button);
        actions.add(button);
    }

    private static void setEnabled(List<JButton> actions, boolean enabled) {
        actions.forEach(button -> button.setEnabled(enabled));
    }
}
