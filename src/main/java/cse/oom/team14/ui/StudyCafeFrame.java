package cse.oom.team14.ui;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.command.Command;
import cse.oom.team14.booking.command.CommandAction;
import cse.oom.team14.booking.command.CommandFileLogger;
import cse.oom.team14.booking.command.CommandListener;
import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.common.CafeSession;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRejectedException;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.seat.model.Seat;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;

public class StudyCafeFrame extends JFrame {
    private final CafeSession cafe;
    private final BookingService bookingService;
    private final CommandManager commandManager;
    private final OrderService orderService;
    private final BookingBar bookingBar;
    private final List<SeatButton> buttons = new ArrayList<>();

    private Seat selectedSeat;
    private JLabel selectedLabel;
    private JTextArea logArea;
    private JLabel saveLabel;
    private OrderPanel orderPanel;

    public StudyCafeFrame(CafeSession cafe, BookingService bookingService, CommandManager commandManager,
                          OrderService orderService, PriceList prices) {
        super("무인 스터디카페 좌석 및 음료 예약 시스템");
        if (cafe == null) throw new IllegalArgumentException("cafe must not be null");
        if (bookingService == null) throw new IllegalArgumentException("bookingService must not be null");
        if (commandManager == null) throw new IllegalArgumentException("commandManager must not be null");
        if (orderService == null) throw new IllegalArgumentException("orderService must not be null");
        if (prices == null) throw new IllegalArgumentException("prices must not be null");
        this.cafe = cafe;
        this.bookingService = bookingService;
        this.commandManager = commandManager;
        this.orderService = orderService;
        this.bookingBar = new BookingBar(prices, this::refreshQuote);
        setLayout(new BorderLayout());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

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

    private void buildCenterTabs() {
        JPanel gridPanel = new JPanel(new GridLayout(1, 2, 12, 6));
        gridPanel.setBorder(BorderFactory.createTitledBorder("좌석 현황"));
        gridPanel.add(zonePanel("A구역(1~6)", 1));
        gridPanel.add(zonePanel("B구역(7~12)", 2));

        orderPanel = new OrderPanel(orderService, cafe.members(), this::guarded, this::onMembersChanged);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("좌석", new JScrollPane(gridPanel));
        tabs.addTab("음료 주문", orderPanel);
        add(tabs, BorderLayout.CENTER);
    }

    private JPanel zonePanel(String title, int zone) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        JPanel grid = new JPanel(new GridLayout(3, 2, 6, 6));
        for (Seat seat : cafe.seats()) {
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
        north.add(bookingBar, BorderLayout.EAST);
        bottom.add(north, BorderLayout.NORTH);

        JPanel seatActions = new JPanel(new GridLayout(1, 7, 6, 6));
        seatActions.add(actionButton("예약하기", this::doReserve));
        seatActions.add(actionButton("입실하기", () -> bookingService.checkIn(selectedSeat)));
        seatActions.add(actionButton("외출하기", () -> bookingService.goOut(selectedSeat)));
        seatActions.add(actionButton("복귀하기", () -> bookingService.back(selectedSeat)));
        seatActions.add(actionButton("퇴실하기", () -> bookingService.checkOut(selectedSeat)));
        seatActions.add(actionButton("청소완료", () -> bookingService.clean(selectedSeat)));
        seatActions.add(actionButton("예약취소", () -> bookingService.cancel(selectedSeat)));

        JPanel globalActions = new JPanel(new GridLayout(1, 4, 6, 6));
        globalActions.add(plainButton("되돌리기(Undo)", this::doUndo));
        globalActions.add(plainButton("다시실행(Redo)", this::doRedo));
        globalActions.add(plainButton("저장하기", () -> saveData("수동")));
        globalActions.add(plainButton("좌석 초기화", () -> bookingService.resetSeats(cafe.seats())));

        JPanel actions = new JPanel(new GridLayout(2, 1, 6, 6));
        actions.add(seatActions);
        actions.add(globalActions);
        bottom.add(actions, BorderLayout.CENTER);

        saveLabel = new JLabel("저장 폴더: data/ (명령 이력: data/command.log)");
        bottom.add(saveLabel, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);
    }

    private JButton actionButton(String label, Runnable action) {
        return plainButton(label, () -> guarded(action));
    }

    private JButton plainButton(String label, Runnable action) {
        JButton button = new JButton(label);
        button.setFocusPainted(false);
        button.addActionListener(e -> action.run());
        return button;
    }

    private void doReserve() {
        Integer hours = bookingBar.hours().orElse(null);
        if (hours == null) {
            JOptionPane.showMessageDialog(this, "이용 시간을 선택하세요.");
            return;
        }
        String memberId = bookingBar.memberId().orElse("");
        if (memberId.isBlank()) {
            JOptionPane.showMessageDialog(this, "예약할 회원을 선택하세요.");
            return;
        }
        TimeRange period = bookingService.periodOf(hours);
        TicketSelection selection = bookingBar.selection(memberId, hours, period);
        bookingService.reserve(memberId, selectedSeat, hours, selection);
    }

    private void onMembersChanged() {
        saveData("회원 등록");
        refreshMembers();
    }

    private void refreshMembers() {
        List<String> ids = new ArrayList<>();
        cafe.members().getMembers().forEach(member -> ids.add(member.getMemberId()));
        bookingBar.setMembers(ids);
    }

    private void saveData(String reason) {
        try {
            cafe.save();
            saveLabel.setText("저장 완료 (" + reason + ", " + LocalTime.now() + ") — data/ 폴더");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "저장 실패: " + ex.getMessage());
        }
    }

    private void registerCommandListeners() {
        commandManager.addListener(new CommandFileLogger(cafe.store()));
        commandManager.addListener(new CommandListener() {
            @Override public void onExecuted(Command command) { report(command.getDescription() + " 완료"); }
            @Override public void onUndone(Command command)   { report(command.getDescription() + " 되돌리기 완료"); }
            @Override public void onRedone(Command command)   { report(command.getDescription() + " 다시 실행 완료"); }

            @Override
            public void onFailed(CommandAction action, Command command, RuntimeException cause) {
                logLine(command.getDescription() + " " + action.label() + " 실패: " + cause.getMessage());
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
        east.add(new SeatLegendPanel(), BorderLayout.SOUTH);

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
        selectedLabel.setText(selectedSeat == null ? "좌석을 클릭하세요"
                : "선택: " + selectedSeat.getDisplayName() + "  상태: " + selectedSeat.getStateName());
        refreshQuote();
    }

    private void refreshQuote() {
        Integer hours = bookingBar.hours().orElse(null);
        if (hours == null || selectedSeat == null) {
            bookingBar.showQuote("예상 요금: -");
            return;
        }
        String memberId = bookingBar.memberId().orElse("");
        try {
            TimeRange period = bookingService.periodOf(hours);
            PricingQuote quote = bookingService.quote(selectedSeat, hours,
                    bookingBar.selection(memberId, hours, period));
            bookingBar.showQuote("예상 요금: " + quote.seatFeeWon() + "원 (" + quote.policyName() + ")");
        } catch (PricingRejectedException ex) {
            bookingBar.showQuote("예상 요금: " + ex.getMessage());
        } catch (RuntimeException ex) {
            bookingBar.showQuote("예상 요금: 계산 불가");
        }
    }

    private void refreshAll() {
        refreshMembers();
        if (cafe.seats().isEmpty()) {
            selectedSeat = null;
        } else if (selectedSeat == null) {
            selectedSeat = cafe.seats().get(0);
        }
        refreshSeats();
        orderPanel.refresh();
    }

    private void guarded(Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        } catch (PricingRejectedException ex) {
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
}
