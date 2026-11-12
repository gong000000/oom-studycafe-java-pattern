package cse.oom.team14.ui;

import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import java.awt.FlowLayout;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

final class BookingBar extends JPanel {
    private static final long serialVersionUID = 1L;

    private record TicketChoice(String label, int weeks) {
        @Override public String toString() { return label; }
    }

    private final JComboBox<String> memberCombo = new JComboBox<>();
    private final JComboBox<TicketChoice> ticketCombo = new JComboBox<>();
    private final JComboBox<Integer> hoursCombo = new JComboBox<>();
    private final JLabel quoteLabel = new JLabel("예상 요금: -");

    BookingBar(PriceList prices, Runnable onSelectionChanged) {
        super(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        List<TicketChoice> choices = new ArrayList<>();
        choices.add(new TicketChoice("1회 이용권", 0));
        for (int weeks : prices.periodPassWeeks()) {
            choices.add(new TicketChoice(weeks + "주 정액권", weeks));
        }
        choices.forEach(ticketCombo::addItem);
        prices.singleUseHours().forEach(hoursCombo::addItem);

        add(new JLabel("예약 회원"));
        add(memberCombo);
        add(new JLabel("이용권"));
        add(ticketCombo);
        add(new JLabel("이용 시간"));
        add(hoursCombo);
        add(quoteLabel);
        ticketCombo.addActionListener(e -> onSelectionChanged.run());
        hoursCombo.addActionListener(e -> onSelectionChanged.run());
    }

    Optional<String> memberId() {
        return Optional.ofNullable((String) memberCombo.getSelectedItem());
    }

    Optional<Integer> hours() {
        return Optional.ofNullable((Integer) hoursCombo.getSelectedItem());
    }

    TicketSelection selection(String memberId, int hours, TimeRange period) {
        TicketChoice choice = (TicketChoice) ticketCombo.getSelectedItem();
        if (choice == null || choice.weeks() == 0) {
            return new TicketSelection.SingleUse(hours);
        }
        TimeRange validity = new TimeRange(period.start(), period.start().plus(Duration.ofDays(7L * choice.weeks())));
        return new TicketSelection.PeriodPass("pass-" + choice.weeks() + "w-" + memberId,
                choice.weeks(), validity, Optional.empty());
    }

    void setMembers(List<String> memberIds) {
        String selected = (String) memberCombo.getSelectedItem();
        memberCombo.removeAllItems();
        memberIds.forEach(memberCombo::addItem);
        if (selected != null && memberIds.contains(selected)) {
            memberCombo.setSelectedItem(selected);
        }
    }

    void setSelectedMember(String memberId) {
        if (memberId != null && !memberId.isBlank()) {
            memberCombo.setSelectedItem(memberId);
        }
    }

    void showQuote(String text) {
        quoteLabel.setText(text);
    }
}
