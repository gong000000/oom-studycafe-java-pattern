package cse.oom.team14.ui;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.pass.PeriodPass;
import cse.oom.team14.pass.PeriodPassService;
import cse.oom.team14.payment.Bill;
import cse.oom.team14.payment.BillLine;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.PaymentReceipt;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.payment.PointChargeService;
import cse.oom.team14.pricing.PriceList;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ItemEvent;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** 결제·환불·정액권·포인트 충전과 영수증을 처리한다. */
final class PaymentPanel extends JPanel {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PaymentService payments;
    private final PeriodPassService passes;
    private final PointChargeService pointCharges;
    private final PriceList prices;
    private final ZoneId zone;
    private final Consumer<Runnable> guard;
    private final Consumer<String> receiptDisplay;
    private final JLabel points = new JLabel(" ");
    private final JLabel total = new JLabel(" ");
    private final JLabel status = new JLabel(" ");
    private final JLabel passStatus = new JLabel(" ");
    private final JComboBox<PaymentMethod> method = new JComboBox<>(PaymentMethod.values());
    private final JComboBox<Integer> passWeeks = new JComboBox<>();
    private final JTextField pointAmount = new JTextField("10000", 8);
    private final JTextField cashReceived = new JTextField(8);
    private final JButton pay = new JButton("결제");
    private final JButton refund = new JButton("환불");
    private final JButton buyPass = new JButton("정액권 구매");
    private final JButton chargePoints = new JButton("포인트 충전");
    private final DefaultTableModel billModel = model("구분", "항목", "금액");
    private final DefaultTableModel historyModel = model("일시", "회원", "금액", "수단", "상태", "설명");
    private final JTable billTable = new JTable(billModel);
    private final JTable historyTable = new JTable(historyModel);
    private final List<Payment> shownPayments = new ArrayList<>();
    private Member user;

    PaymentPanel(PaymentService payments, PeriodPassService passes, PointChargeService pointCharges,
                 PriceList prices, ZoneId zone, Consumer<Runnable> guard, Consumer<String> receiptDisplay) {
        super(new BorderLayout(6, 6));
        if (payments == null) throw new IllegalArgumentException("결제 서비스가 필요합니다.");
        if (passes == null) throw new IllegalArgumentException("정액권 서비스가 필요합니다.");
        if (pointCharges == null) throw new IllegalArgumentException("포인트 충전 서비스가 필요합니다.");
        if (prices == null) throw new IllegalArgumentException("가격표가 필요합니다.");
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        if (guard == null) throw new IllegalArgumentException("예외 처리기가 필요합니다.");
        if (receiptDisplay == null) throw new IllegalArgumentException("영수증 표시기가 필요합니다.");
        this.payments = payments;
        this.passes = passes;
        this.pointCharges = pointCharges;
        this.zone = zone;
        this.guard = guard;
        this.receiptDisplay = receiptDisplay;
        this.prices = prices;
        setBorder(BorderFactory.createTitledBorder("결제"));

        JPanel paymentRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        paymentRow.add(points);
        paymentRow.add(new JLabel("결제 수단"));
        paymentRow.add(method);
        JLabel cashLabel = new JLabel("받은 현금");
        cashLabel.setLabelFor(cashReceived);
        paymentRow.add(cashLabel);
        paymentRow.add(cashReceived);
        paymentRow.add(new JLabel("원"));
        method.addItemListener(e -> {
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            cashReceived.setText("");
            syncButtons();
        });
        pay.addActionListener(e -> guard.accept(this::payBill));
        refund.addActionListener(e -> guard.accept(this::refundPayment));
        paymentRow.add(pay);
        paymentRow.add(refund);
        paymentRow.add(total);
        JPanel passRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        passRow.add(new JLabel("정액권"));
        passWeeks.setPrototypeDisplayValue(4);
        prices.periodPassWeeks().forEach(passWeeks::addItem);
        buyPass.addActionListener(e -> guard.accept(this::buyPeriodPass));
        passRow.add(passWeeks);
        passRow.add(buyPass);
        passRow.add(passStatus);
        JPanel pointRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        pointRow.add(new JLabel("포인트 충전"));
        pointRow.add(pointAmount);
        pointRow.add(new JLabel("원"));
        chargePoints.addActionListener(e -> guard.accept(this::chargePointBalance));
        pointRow.add(chargePoints);
        JPanel controls = new JPanel(new GridLayout(0, 1, 2, 2));
        controls.add(paymentRow);
        controls.add(passRow);
        controls.add(pointRow);
        add(controls, BorderLayout.NORTH);

        billTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.getSelectionModel().addListSelectionListener(e -> syncButtons());
        JScrollPane billScroll = new JScrollPane(billTable);
        billScroll.setBorder(BorderFactory.createTitledBorder("미결제 항목"));
        JScrollPane historyScroll = new JScrollPane(historyTable);
        historyScroll.setBorder(BorderFactory.createTitledBorder("결제 내역"));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, billScroll, historyScroll);
        split.setResizeWeight(0.45);
        add(split, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        setUser(null);
    }

    void setUser(Member user) {
        this.user = user;
        cashReceived.setText("");
        refresh();
    }

    void refresh() {
        billModel.setRowCount(0);
        historyModel.setRowCount(0);
        shownPayments.clear();
        if (user == null) {
            points.setText("로그인하세요");
            total.setText(" ");
            status.setText(" ");
            passStatus.setText(" ");
            syncButtons();
            return;
        }
        if (user.isAdmin()) {
            points.setText("관리자 계정");
            passStatus.setText(" ");
            Bill bill = payments.bill(user);
            fillBill(bill);
            addPayments(payments.paymentsFor(user));
        } else {
            points.setText("보유 포인트 " + String.format("%,d", user.getPointBalanceWon()) + "원");
            List<PeriodPass> owned = passes.activePasses(user);
            int remaining = owned.stream().mapToInt(PeriodPass::remainingUses).sum();
            passStatus.setText(owned.isEmpty() ? "보유 정액권 없음"
                    : owned.size() + "장 · 잔여 " + remaining + "회");
            Bill bill = payments.bill(user);
            fillBill(bill);
            addPayments(payments.paymentsFor(user));
        }
        syncButtons();
    }

    private void fillBill(Bill bill) {
        for (BillLine line : bill.lines()) {
            billModel.addRow(new Object[]{line.type().label(), line.description(),
                    String.format("%,d", line.amountWon())});
        }
        total.setText("합계 " + String.format("%,d", bill.totalWon()) + "원");
    }

    private void addPayments(List<Payment> list) {
        for (Payment payment : list) {
            shownPayments.add(payment);
            long refunded = payments.book().refundedWon(payment.id());
            String state = refunded == 0 ? "결제 완료"
                    : refunded >= payment.amountWon() ? "환불 완료" : "부분 환불";
            historyModel.addRow(new Object[]{
                    TIME.format(payment.paidAt().atZone(zone)),
                    payment.memberId(),
                    String.format("%,d", payment.amountWon()),
                    payment.method().label(),
                    state,
                    payment.description()
            });
        }
    }

    private void syncButtons() {
        boolean loggedIn = user != null;
        boolean admin = loggedIn && user.isAdmin();
        Bill bill = loggedIn ? payments.bill(user) : null;
        pay.setEnabled(loggedIn && !admin && bill != null && !bill.isEmpty());
        method.setEnabled(loggedIn && !admin);
        cashReceived.setEnabled(loggedIn && !admin && method.getSelectedItem() == PaymentMethod.CASH);
        refund.setEnabled(admin && historyTable.getSelectedRow() >= 0);
        buyPass.setEnabled(loggedIn && !admin);
        passWeeks.setEnabled(loggedIn && !admin);
        chargePoints.setEnabled(loggedIn && !admin);
        pointAmount.setEnabled(loggedIn && !admin);
    }

    private void payBill() {
        if (user == null || user.isAdmin()) throw new IllegalStateException("회원으로 로그인하세요.");
        PaymentMethod selected = (PaymentMethod) method.getSelectedItem();
        long received = cashReceivedWon();
        PaymentReceipt receipt = payments.payWithReceipt(user, selected, received);
        Payment payment = receipt.payment();
        cashReceived.setText("");
        status.setText("결제 완료: " + String.format("%,d", payment.amountWon()) + "원 ("
                + payment.method().label() + ")");
        refresh();
        showReceipt(payment, receipt.bill().lines(), received);
    }

    private void refundPayment() {
        if (user == null || !user.isAdmin()) throw new IllegalStateException("관리자만 환불할 수 있습니다.");
        int row = historyTable.getSelectedRow();
        if (row < 0 || row >= shownPayments.size()) {
            throw new IllegalStateException("환불할 결제를 선택하세요.");
        }
        Payment payment = shownPayments.get(row);
        long refundable = payments.refundableWon(payment);
        if (refundable <= 0) throw new IllegalStateException("남은 환불 금액이 없습니다.");
        String amountText = JOptionPane.showInputDialog(this,
                "환불 금액을 입력하세요. (최대 " + String.format("%,d", refundable) + "원)",
                Long.toString(refundable));
        if (amountText == null || amountText.isBlank()) return;
        long amount;
        try {
            amount = Long.parseLong(amountText.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("환불 금액은 숫자로 입력하세요.");
        }
        String reason = JOptionPane.showInputDialog(this, "환불 사유를 입력하세요.", "관리자 환불");
        if (reason == null || reason.isBlank()) return;
        payments.refund(user, payment, amount, reason.trim());
        status.setText("환불 완료: " + String.format("%,d", amount) + "원");
        refresh();
    }

    private void chargePointBalance() {
        if (user == null || user.isAdmin()) throw new IllegalStateException("회원으로 로그인하세요.");
        long amount;
        try {
            amount = Long.parseLong(pointAmount.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("포인트 충전 금액은 숫자로 입력하세요.");
        }
        PaymentMethod selected = (PaymentMethod) method.getSelectedItem();
        long received = cashReceivedWon();
        Payment payment = pointCharges.purchase(user, amount, selected, received);
        cashReceived.setText("");
        status.setText("포인트 충전 완료: " + String.format("%,d", payment.amountWon()) + "원");
        refresh();
        showReceipt(payment, List.of(), received);
    }

    private void buyPeriodPass() {
        if (user == null || user.isAdmin()) throw new IllegalStateException("회원으로 로그인하세요.");
        Integer weeks = (Integer) passWeeks.getSelectedItem();
        if (weeks == null) throw new IllegalStateException("정액권 기간을 선택하세요.");
        PaymentMethod selected = (PaymentMethod) method.getSelectedItem();
        long received = cashReceivedWon();
        PeriodPass pass = passes.purchase(user, weeks, selected, received);
        cashReceived.setText("");
        status.setText("정액권 구매 완료: " + pass.displayName() + " ("
                + String.format("%,d", pass.priceWon()) + "원)");
        refresh();
        showReceipt(payments.book().require(pass.paymentId()), List.of(), received);
    }

    private void showReceipt(Payment payment, List<BillLine> lines, long received) {
        StringBuilder text = new StringBuilder("스터디카페 영수증\n\n")
                .append("결제 번호: ").append(payment.id())
                .append("\n회원: ").append(payment.memberId())
                .append("\n결제 시각: ").append(TIME.format(payment.paidAt().atZone(zone)))
                .append("\n결제 수단: ").append(payment.method().label()).append("\n\n");
        if (lines.isEmpty()) {
            text.append(String.format("%s  %,d원\n", payment.description(), payment.amountWon()));
        }
        for (BillLine line : lines) {
            text.append(String.format("%s · %s  %,d원\n",
                    line.type().label(), line.description(), line.amountWon()));
        }
        text.append(String.format("\n결제 합계: %,d원\n", payment.amountWon()));
        if (payment.method() == PaymentMethod.CASH) {
            text.append(String.format("받은 현금: %,d원\n거스름돈: %,d원\n",
                    received, received - payment.amountWon()));
        }
        receiptDisplay.accept(text.toString());
    }

    private long cashReceivedWon() {
        if (method.getSelectedItem() != PaymentMethod.CASH) return 0;
        try {
            return Long.parseLong(cashReceived.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("받은 현금은 원 단위 숫자로 입력하세요.");
        }
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
