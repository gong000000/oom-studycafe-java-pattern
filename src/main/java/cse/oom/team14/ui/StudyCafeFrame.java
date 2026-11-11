package cse.oom.team14.ui;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.Reservation;
import cse.oom.team14.booking.command.BackCommand;
import cse.oom.team14.booking.command.CheckInCommand;
import cse.oom.team14.booking.command.CheckOutCommand;
import cse.oom.team14.booking.command.CleanCommand;
import cse.oom.team14.booking.command.Command;
import cse.oom.team14.booking.command.CommandFileLogger;
import cse.oom.team14.booking.command.CommandListener;
import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.booking.command.GoOutCommand;
import cse.oom.team14.booking.command.ResetSeatsCommand;
import cse.oom.team14.common.DataStore;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRejectedException;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.AwayState;
import cse.oom.team14.seat.state.CleaningState;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.OccupiedState;
import cse.oom.team14.seat.state.ReservedState;
import cse.oom.team14.seat.state.SeatState;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

public class StudyCafeFrame extends JFrame {
    private final List<Seat> seats = new ArrayList<>();
    private final List<SeatButton> buttons = new ArrayList<>();
    private final DataStore store;
    private final CommandManager commandManager = new CommandManager();
    private final BookingService bookingService;
    private final JComboBox<String> memberCombo = new JComboBox<>();
    private final JComboBox<Integer> hoursCombo = new JComboBox<>(new Integer[]{2, 3, 4, 6});
    private MemberRegistry memberRegistry;
    private OrderBook orderBook;
    private OrderPanel orderPanel;
    private Seat selectedSeat;
    private JLabel selectedLabel;
    private JLabel quoteLabel;
    private JTextArea logArea;
    private JLabel saveLabel;

    public StudyCafeFrame(DataStore store, PricingService pricing) {
        super("무인 스터디카페 좌석 및 음료 예약 시스템");
        if (store == null) throw new IllegalArgumentException("store must not be null");
        if (pricing == null) throw new IllegalArgumentException("pricing must not be null");
        this.store = store;
        this.bookingService = new BookingService(pricing, commandManager);
        setLayout(new BorderLayout());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        loadData();
        buildCenterTabs();
        buildControlBar();
        buildLogAndLegend();
        registerCommandListeners();
        refreshAll();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveData("종료");
            }
        });
    }

    private interface Loader<T> {
        List<T> load() throws IOException, ClassNotFoundException;
    }

    private <T> List<T> loadOrEmpty(String what, Loader<T> loader) {
        try {
            return loader.load();
        } catch (Exception e) {
            System.out.println(what + " 파일을 읽지 못해 기본값으로 시작합니다: " + e.getMessage());
            return List.of();
        }
    }

    private void loadData() {
        List<Seat> loadedSeats = loadOrEmpty("좌석", store::loadSeats);
        if (loadedSeats.isEmpty()) {
            for (int i = 1; i <= 6; i++) seats.add(new Seat(i, 1, 1));
            for (int i = 7; i <= 12; i++) seats.add(new Seat(i, 1, 2));
        } else {
            seats.addAll(loadedSeats);
        }
        selectedSeat = seats.get(0);

        memberRegistry = new MemberRegistry(loadOrEmpty("회원", store::loadMembers));
        orderBook = new OrderBook(loadOrEmpty("주문", store::loadOrders));
    }

    private void saveData(String reason) {
        try {
            store.saveSeats(seats);
            store.saveMembers(memberRegistry.getMembers());
            store.saveOrders(orderBook.getOrders());
            saveLabel.setText("저장 완료 (" + reason + ", " + LocalTime.now() + ") — data/ 폴더");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "저장 실패: " + ex.getMessage());
        }
    }

    private void buildCenterTabs() {
        JPanel gridPanel = new JPanel(new GridLayout(1, 2, 12, 6));
        gridPanel.setBorder(BorderFactory.createTitledBorder("좌석 현황"));
        gridPanel.add(zonePanel("A구역(1~6)", 1));
        gridPanel.add(zonePanel("B구역(7~12)", 2));

        orderPanel = new OrderPanel(orderBook, memberRegistry, this::runCommand, this::onMembersChanged);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("좌석", new JScrollPane(gridPanel));
        tabs.addTab("음료 주문", orderPanel);
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel zonePanel(String title, int zone) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        JPanel grid = new JPanel(new GridLayout(3, 2, 6, 6));
        for (Seat seat : seats) {
            if (seat.getZone() != zone) continue;
            SeatButton button = new SeatButton(seat);
            button.addActionListener(e -> {
                selectedSeat = seat;
                refreshSeats();
            });
            buttons.add(button);
            grid.add(button);
        }
        panel.add(grid, BorderLayout.CENTER);
        return panel;
    }

    private void buildControlBar() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(BorderFactory.createTitledBorder("선택한 좌석 작업"));

        JPanel north = new JPanel(new BorderLayout(8, 4));
        selectedLabel = new JLabel("좌석을 클릭하세요");
        selectedLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        north.add(selectedLabel, BorderLayout.WEST);
        north.add(buildBookingBar(), BorderLayout.EAST);
        bottom.add(north, BorderLayout.NORTH);

        JPanel seatActions = new JPanel(new GridLayout(1, 7, 6, 6));
        seatActions.add(plainButton("예약하기", this::doReserve));
        seatActions.add(commandButton("입실하기", CheckInCommand::new));
        seatActions.add(commandButton("외출하기", GoOutCommand::new));
        seatActions.add(commandButton("복귀하기", BackCommand::new));
        seatActions.add(commandButton("퇴실하기", CheckOutCommand::new));
        seatActions.add(commandButton("청소완료", CleanCommand::new));
        seatActions.add(plainButton("예약취소", this::doCancelReservation));

        JPanel globalActions = new JPanel(new GridLayout(1, 4, 6, 6));
        globalActions.add(plainButton("되돌리기(Undo)", this::doUndo));
        globalActions.add(plainButton("다시실행(Redo)", this::doRedo));
        globalActions.add(plainButton("저장하기", () -> saveData("수동")));
        globalActions.add(plainButton("좌석 초기화", this::doReset));

        JPanel actions = new JPanel(new GridLayout(2, 1, 6, 6));
        actions.add(seatActions);
        actions.add(globalActions);
        bottom.add(actions, BorderLayout.CENTER);

        saveLabel = new JLabel("저장 폴더: data/ (명령 이력: data/command.log)");
        bottom.add(saveLabel, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);
    }

    private JPanel buildBookingBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        bar.add(new JLabel("예약 회원"));
        bar.add(memberCombo);
        bar.add(new JLabel("이용 시간"));
        bar.add(hoursCombo);
        quoteLabel = new JLabel("예상 요금: -");
        bar.add(quoteLabel);
        hoursCombo.addActionListener(e -> refreshQuote());
        return bar;
    }

    private JButton commandButton(String label, Function<Seat, Command> factory) {
        return plainButton(label, () -> runCommand(factory.apply(selectedSeat)));
    }

    private JButton plainButton(String label, Runnable action) {
        JButton button = new JButton(label);
        button.setFocusPainted(false);
        button.addActionListener(e -> action.run());
        return button;
    }

    private void doReserve() {
        String memberId = (String) memberCombo.getSelectedItem();
        if (memberId == null) {
            JOptionPane.showMessageDialog(this, "먼저 음료 주문 탭에서 회원을 등록하세요.");
            return;
        }
        int hours = (Integer) hoursCombo.getSelectedItem();
        try {
            Reservation reservation = bookingService.reserve(memberId, selectedSeat, selectedPeriod(hours),
                    new TicketSelection.SingleUse(hours));
            logLine(reservation.seatKey() + " 예약 " + hours + "시간 "
                    + reservation.seatFeeWon() + "원 (" + reservation.pricingPolicy() + ")");
        } catch (PricingRejectedException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void doCancelReservation() {
        try {
            bookingService.cancel(selectedSeat);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private TimeRange selectedPeriod(int hours) {
        Instant start = Instant.now().truncatedTo(ChronoUnit.HOURS);
        return new TimeRange(start, start.plus(hours, ChronoUnit.HOURS));
    }

    private void refreshQuote() {
        Integer hours = (Integer) hoursCombo.getSelectedItem();
        if (hours == null || selectedSeat == null) {
            quoteLabel.setText("예상 요금: -");
            return;
        }
        try {
            PricingQuote quote = bookingService.quote(selectedSeat, selectedPeriod(hours),
                    new TicketSelection.SingleUse(hours));
            quoteLabel.setText("예상 요금: " + quote.seatFeeWon() + "원 (" + quote.strategyId() + ")");
        } catch (RuntimeException ex) {
            quoteLabel.setText("예상 요금: 계산 불가");
        }
    }

    private void onMembersChanged() {
        saveData("회원 등록");
        refreshMembers();
    }

    private void refreshMembers() {
        String selected = (String) memberCombo.getSelectedItem();
        memberCombo.removeAllItems();
        for (Member m : memberRegistry.getMembers()) {
            memberCombo.addItem(m.getMemberId());
        }
        if (selected != null && memberRegistry.find(selected).isPresent()) {
            memberCombo.setSelectedItem(selected);
        }
    }

    private void runCommand(Command command) {
        try {
            commandManager.execute(command);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void doUndo() {
        if (!commandManager.canUndo()) {
            JOptionPane.showMessageDialog(this, "되돌릴 내역이 없습니다.");
            return;
        }
        try {
            commandManager.undo();
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void doRedo() {
        if (!commandManager.canRedo()) {
            JOptionPane.showMessageDialog(this, "다시 실행할 내역이 없습니다.");
            return;
        }
        try {
            commandManager.redo();
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void doReset() {
        runCommand(new ResetSeatsCommand(seats));
    }

    private void registerCommandListeners() {
        commandManager.addListener(new CommandFileLogger(store));
        commandManager.addListener(new CommandListener() {
            @Override public void onExecuted(Command command) { report(command.getDescription() + " 완료"); }
            @Override public void onUndone(Command command)   { report(command.getDescription() + " 되돌리기 완료"); }
            @Override public void onRedone(Command command)   { report(command.getDescription() + " 다시 실행 완료"); }

            @Override
            public void onFailed(String action, Command command, RuntimeException cause) {
                String what = switch (action) {
                    case "UNDO" -> "되돌리기";
                    case "REDO" -> "다시 실행";
                    default -> "실행";
                };
                logLine(command.getDescription() + " " + what + " 실패: " + cause.getMessage());
            }
        });
    }

    private void report(String message) {
        logLine(message);
        afterChange();
    }

    private void buildLogAndLegend() {
        JPanel east = new JPanel(new BorderLayout());
        east.setBorder(BorderFactory.createTitledBorder("실행 기록"));
        logArea = new JTextArea(8, 28);
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        east.add(new JScrollPane(logArea), BorderLayout.CENTER);

        JPanel legend = new JPanel(new GridLayout(0, 1, 2, 2));
        legend.setBorder(BorderFactory.createTitledBorder("좌석 범례"));
        List<SeatState> legendStates = List.of(
                EmptyState.INSTANCE, ReservedState.INSTANCE, OccupiedState.INSTANCE,
                AwayState.INSTANCE, CleaningState.INSTANCE);
        for (SeatState state : legendStates) {
            legend.add(new JLabel(state.getName(), new ColorIcon(SeatPalette.of(state)), SwingConstants.LEFT));
        }
        east.add(legend, BorderLayout.SOUTH);

        add(east, BorderLayout.EAST);
    }

    private void logLine(String message) {
        logArea.append(message + "\n");
    }

    private void afterChange() {
        refreshAll();
        saveData("자동");
    }

    private void refreshSeats() {
        for (SeatButton button : buttons) {
            button.refresh();
        }
        selectedLabel.setText("선택: " + selectedSeat.getDisplayName()
                + "  상태: " + selectedSeat.getStateName());
        refreshQuote();
    }

    private void refreshAll() {
        refreshMembers();
        refreshSeats();
        orderPanel.refresh();
    }

    private static final class ColorIcon implements Icon {
        private static final int SIZE = 14;
        private final Color color;

        ColorIcon(Color color) { this.color = color; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRect(x, y, SIZE, SIZE);
            g.setColor(Color.DARK_GRAY);
            g.drawRect(x, y, SIZE - 1, SIZE - 1);
        }
        @Override public int getIconWidth() { return SIZE; }
        @Override public int getIconHeight() { return SIZE; }
    }
}
