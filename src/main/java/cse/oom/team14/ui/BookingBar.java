package cse.oom.team14.ui;

import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TicketSelections;
import cse.oom.team14.pricing.TimeRange;
import java.awt.FlowLayout;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/** 예약 시작 시각·이용권·이용 시간 입력을 담당한다. */
final class BookingBar extends JPanel {
    private static final long serialVersionUID = 1L;
    static final DateTimeFormatter STORE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    private record TicketChoice(String label, int weeks) {
        @Override public String toString() { return label; }
    }

    private final ZoneId zone;

    private final JTextField startField = new JTextField(16);
    private final JComboBox<TicketChoice> ticketCombo = new JComboBox<>();
    private final JComboBox<Integer> hoursCombo = new JComboBox<>();
    private final JLabel quoteLabel = new JLabel("예상 요금: -");

    BookingBar(PriceList prices, ZoneId zone, Runnable onSelectionChanged) {
        super(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        if (zone == null) throw new IllegalArgumentException("zone must not be null");
        this.zone = zone;
        List<TicketChoice> choices = new ArrayList<>();
        choices.add(new TicketChoice("1회 이용권", 0));
        for (int weeks : prices.periodPassWeeks()) {
            choices.add(new TicketChoice(weeks + "주 정액권", weeks));
        }
        choices.forEach(ticketCombo::addItem);
        prices.singleUseHours().forEach(hoursCombo::addItem);

        JLabel startLabel = new JLabel("시작 시각");
        startLabel.setLabelFor(startField);
        startField.setToolTipText("한국 시각 yyyy-MM-dd HH:mm · 비우면 지금");
        add(startLabel);
        add(startField);
        JLabel ticketLabel = new JLabel("이용권");
        ticketLabel.setLabelFor(ticketCombo);
        add(ticketLabel);
        add(ticketCombo);
        JLabel hoursLabel = new JLabel("시간");
        hoursLabel.setLabelFor(hoursCombo);
        add(hoursLabel);
        add(hoursCombo);
        add(quoteLabel);
        ticketCombo.addActionListener(e -> onSelectionChanged.run());
        hoursCombo.addActionListener(e -> onSelectionChanged.run());
        startField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { onSelectionChanged.run(); }
            @Override public void removeUpdate(DocumentEvent e) { onSelectionChanged.run(); }
            @Override public void changedUpdate(DocumentEvent e) { onSelectionChanged.run(); }
        });
    }

    Optional<Integer> hours() {
        return Optional.ofNullable((Integer) hoursCombo.getSelectedItem());
    }

    TicketSelection selection(String memberId, int hours, TimeRange period) {
        TicketChoice choice = (TicketChoice) ticketCombo.getSelectedItem();
        if (choice == null || choice.weeks() == 0) {
            return TicketSelections.singleUse(hours);
        }
        return TicketSelections.periodPass(memberId, choice.weeks(), period);
    }

    TimeRange period(int hours) {
        String entered = startField.getText().trim();
        try {
            Instant start = entered.isEmpty()
                    ? Instant.now().truncatedTo(ChronoUnit.MINUTES)
                    : LocalDateTime.parse(entered, STORE_TIME).atZone(zone).toInstant();
            return new TimeRange(start, start.plus(hours, ChronoUnit.HOURS));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("시작 시각은 yyyy-MM-dd HH:mm 형식으로 입력하세요. 비우면 지금 예약합니다.");
        }
    }

    void setBookingEnabled(boolean enabled) {
        if (!enabled) {
            startField.setText("");
            ticketCombo.setSelectedIndex(0);
            if (hoursCombo.getItemCount() > 0) hoursCombo.setSelectedIndex(0);
        }
        startField.setEnabled(enabled);
        ticketCombo.setEnabled(enabled);
        hoursCombo.setEnabled(enabled);
    }

    void showQuote(String text) {
        quoteLabel.setText(text);
    }
}
