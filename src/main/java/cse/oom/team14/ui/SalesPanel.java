package cse.oom.team14.ui;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.sales.DailySales;
import cse.oom.team14.sales.DrinkSales;
import cse.oom.team14.sales.MethodSales;
import cse.oom.team14.sales.MonthlySales;
import cse.oom.team14.sales.SalesReport;
import cse.oom.team14.sales.SalesService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** 관리자 매출 통계 화면이다. */
final class SalesPanel extends JPanel {
    private final SalesService sales;
    private final ZoneId zone;
    private final JTextField from = new JTextField(10);
    private final JTextField to = new JTextField(10);
    private final JLabel summary = new JLabel(" ");
    private final DefaultTableModel dailyModel = model("날짜", "결제", "매출", "환불", "순매출", "예약", "이용률");
    private final DefaultTableModel monthlyModel = model("월", "결제", "매출", "환불", "순매출", "평균 이용률");
    private final DefaultTableModel methodModel = model("수단", "건수", "매출", "환불", "순매출");
    private final DefaultTableModel drinkModel = model("음료", "수량", "매출");
    private Member user;

    SalesPanel(SalesService sales, ZoneId zone) {
        super(new BorderLayout(6, 6));
        if (sales == null) throw new IllegalArgumentException("매출 서비스가 필요합니다.");
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        this.sales = sales;
        this.zone = zone;
        setBorder(BorderFactory.createTitledBorder("매출 통계"));

        LocalDate today = LocalDate.now(zone);
        from.setText(today.minusDays(29).toString());
        to.setText(today.toString());
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        controls.add(new JLabel("시작일"));
        controls.add(from);
        controls.add(new JLabel("종료일"));
        controls.add(to);
        JButton apply = new JButton("조회");
        apply.addActionListener(e -> refresh());
        controls.add(apply);
        JPanel summaryRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        summaryRow.add(summary);
        JPanel top = new JPanel(new GridLayout(0, 1, 2, 2));
        top.add(controls);
        top.add(summaryRow);
        add(top, BorderLayout.NORTH);

        JTabbedPane tables = new JTabbedPane();
        tables.addTab("일별", new JScrollPane(new JTable(dailyModel)));
        tables.addTab("월별", new JScrollPane(new JTable(monthlyModel)));
        tables.addTab("결제 수단", new JScrollPane(new JTable(methodModel)));
        tables.addTab("음료", new JScrollPane(new JTable(drinkModel)));
        add(tables, BorderLayout.CENTER);
        setUser(null);
    }

    void setUser(Member user) {
        this.user = user;
        refresh();
    }

    void refresh() {
        dailyModel.setRowCount(0);
        monthlyModel.setRowCount(0);
        methodModel.setRowCount(0);
        drinkModel.setRowCount(0);
        if (user == null || !user.isAdmin()) {
            summary.setText("관리자만 조회할 수 있습니다.");
            return;
        }
        LocalDate start;
        LocalDate end;
        try {
            start = LocalDate.parse(from.getText().trim());
            end = LocalDate.parse(to.getText().trim());
        } catch (DateTimeParseException ex) {
            summary.setText("날짜는 yyyy-MM-dd 형식으로 입력하세요.");
            return;
        }
        if (end.isBefore(start)) {
            summary.setText("종료일은 시작일보다 빠를 수 없습니다.");
            return;
        }
        SalesReport report;
        try {
            report = sales.report(start, end);
        } catch (RuntimeException ex) {
            summary.setText("매출 조회 실패: " + ex.getMessage());
            return;
        }
        for (DailySales row : report.daily()) {
            dailyModel.addRow(new Object[]{
                    row.date(), row.paymentCount(), won(row.revenueWon()), won(row.refundWon()),
                    won(row.netRevenueWon()), row.reservationCount(), percent(row.utilizationPercent())
            });
        }
        for (MonthlySales row : report.monthly()) {
            monthlyModel.addRow(new Object[]{
                    row.month(), row.paymentCount(), won(row.revenueWon()), won(row.refundWon()),
                    won(row.netRevenueWon()), percent(row.averageUtilizationPercent())
            });
        }
        for (MethodSales row : report.methods()) {
            methodModel.addRow(new Object[]{
                    row.method().label(), row.paymentCount(), won(row.revenueWon()),
                    won(row.refundWon()), won(row.netRevenueWon())
            });
        }
        for (DrinkSales row : report.drinks()) {
            drinkModel.addRow(new Object[]{row.drink().getMenuLabel(), row.quantity(), won(row.revenueWon())});
        }
        summary.setText(report.from() + " ~ " + report.to()
                + " · 결제 " + report.paymentCount() + "건"
                + " · 매출 " + won(report.revenueWon())
                + " · 환불 " + won(report.refundWon())
                + " · 순매출 " + won(report.netRevenueWon())
                + " · 평균 이용률 " + percent(report.averageUtilizationPercent()));
    }

    private static String won(long value) {
        return String.format("%,d원", value);
    }

    private static String percent(double value) {
        return String.format("%.1f%%", value);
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
