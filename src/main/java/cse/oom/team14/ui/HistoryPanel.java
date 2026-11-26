package cse.oom.team14.ui;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;
import cse.oom.team14.seat.model.Seat;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** 현재 예약·예약 이력·결제 내역 화면이다. */
final class HistoryPanel extends JPanel {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BookingService booking;
    private final PaymentService payments;
    private final ReservationHistoryBook history;
    private final List<Seat> seats;
    private final ZoneId zone;
    private final Consumer<Runnable> guard;
    private final JLabel status = new JLabel(" ");
    private final JButton cancel = new JButton("예약 취소");
    private final JButton extend = new JButton("예약 연장");
    private final DefaultTableModel reservationModel = model("회원", "좌석", "시작", "종료", "금액", "정책");
    private final DefaultTableModel historyModel = model("기록일", "회원", "좌석", "시작", "종료", "금액", "동작");
    private final DefaultTableModel paymentModel = model("일시", "회원", "금액", "수단", "종류", "설명");
    private final JTable reservationTable = new JTable(reservationModel);
    private final List<Reservation> shownReservations = new ArrayList<>();
    private Member user;

    HistoryPanel(BookingService booking, PaymentService payments, ReservationHistoryBook history,
                 List<Seat> seats, ZoneId zone, Consumer<Runnable> guard) {
        super(new BorderLayout(6, 6));
        if (booking == null) throw new IllegalArgumentException("예약 서비스가 필요합니다.");
        if (payments == null) throw new IllegalArgumentException("결제 서비스가 필요합니다.");
        if (history == null) throw new IllegalArgumentException("예약 이력 저장소가 필요합니다.");
        if (seats == null) throw new IllegalArgumentException("좌석 목록이 필요합니다.");
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        if (guard == null) throw new IllegalArgumentException("예외 처리기가 필요합니다.");
        this.booking = booking;
        this.payments = payments;
        this.history = history;
        this.seats = List.copyOf(seats);
        this.zone = zone;
        this.guard = guard;
        setBorder(BorderFactory.createTitledBorder("예약·이용 내역"));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        controls.add(new JLabel("현재 예약과 결제 내역입니다."));
        cancel.addActionListener(e -> guard.accept(this::cancelSelected));
        extend.addActionListener(e -> guard.accept(this::extendSelected));
        controls.add(cancel);
        controls.add(extend);
        add(controls, BorderLayout.NORTH);

        reservationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        reservationTable.getSelectionModel().addListSelectionListener(e -> syncButtons());
        paymentModel.setColumnIdentifiers(new Object[]{"일시", "회원", "금액", "수단", "종류", "설명"});
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("현재 예약", new JScrollPane(reservationTable));
        tabs.addTab("예약 이력", new JScrollPane(new JTable(historyModel)));
        tabs.addTab("결제 내역", new JScrollPane(new JTable(paymentModel)));
        add(tabs, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        setUser(null);
    }

    void setUser(Member user) {
        this.user = user;
        refresh();
    }

    void refresh() {
        reservationModel.setRowCount(0);
        historyModel.setRowCount(0);
        paymentModel.setRowCount(0);
        shownReservations.clear();
        if (user == null) {
            status.setText("로그인하세요.");
            syncButtons();
            return;
        }
        boolean admin = user.isAdmin();
        for (Reservation reservation : booking.reservations()) {
            if (!admin && !reservation.memberId().equals(user.getMemberId())) continue;
            shownReservations.add(reservation);
            reservationModel.addRow(new Object[]{
                    reservation.memberId(), reservation.seatKey(),
                    TIME.format(reservation.period().start().atZone(zone)),
                    TIME.format(reservation.period().end().atZone(zone)),
                    String.format("%,d원", reservation.seatFeeWon()), reservation.policyName()
            });
        }
        List<ReservationHistoryEntry> entries = admin ? history.all() : history.forMember(user.getMemberId());
        for (ReservationHistoryEntry entry : entries) {
            historyModel.addRow(new Object[]{
                    TIME.format(entry.recordedAt().atZone(zone)), entry.memberId(), entry.seatKey(),
                    TIME.format(entry.period().start().atZone(zone)),
                    TIME.format(entry.period().end().atZone(zone)),
                    String.format("%,d원", entry.feeWon()), entry.action().label()
            });
        }
        for (Payment payment : payments.paymentsFor(user)) {
            paymentModel.addRow(new Object[]{
                    TIME.format(payment.paidAt().atZone(zone)), payment.memberId(),
                    String.format("%,d원", payment.amountWon()), payment.method().label(),
                    payment.kind().label(), payment.description()
            });
        }
        status.setText("예약 " + shownReservations.size() + "건 · 결제 "
                + payments.paymentsFor(user).size() + "건");
        syncButtons();
    }

    private void cancelSelected() {
        if (user == null) throw new IllegalStateException("로그인하세요.");
        Reservation reservation = selected();
        Seat seat = seatOf(reservation);
        if (user.isAdmin()) booking.cancelAsAdmin(seat);
        else booking.cancel(user.getMemberId(), seat);
        status.setText("예약을 취소했습니다.");
        refresh();
    }

    private void extendSelected() {
        if (user == null) throw new IllegalStateException("로그인하세요.");
        Reservation reservation = selected();
        String value = JOptionPane.showInputDialog(this, "연장할 시간을 분 단위로 입력하세요.");
        if (value == null || value.isBlank()) return;
        int minutes;
        try {
            minutes = Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("연장 시간은 숫자로 입력하세요.");
        }
        Seat seat = seatOf(reservation);
        if (user.isAdmin()) booking.extendAsAdmin(seat, minutes);
        else booking.extend(user.getMemberId(), seat, minutes);
        status.setText("예약을 연장했습니다.");
        refresh();
    }

    private Reservation selected() {
        int row = reservationTable.getSelectedRow();
        if (row < 0 || row >= shownReservations.size()) {
            throw new IllegalStateException("예약을 선택하세요.");
        }
        return shownReservations.get(row);
    }

    private Seat seatOf(Reservation reservation) {
        return seats.stream().filter(seat -> seat.getSeatKey().equals(reservation.seatKey()))
                .findFirst().orElseThrow(() -> new IllegalStateException("좌석을 찾을 수 없습니다."));
    }

    private void syncButtons() {
        boolean selected = reservationTable.getSelectedRow() >= 0;
        boolean owner = user != null && (user.isAdmin() || selectedReservationOwned());
        cancel.setEnabled(selected && owner);
        extend.setEnabled(selected && owner);
    }

    private boolean selectedReservationOwned() {
        int row = reservationTable.getSelectedRow();
        return row >= 0 && row < shownReservations.size()
                && shownReservations.get(row).memberId().equals(user.getMemberId());
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }
}
