package cse.oom.team14.ui;

import cse.oom.team14.booking.command.BackCommand;
import cse.oom.team14.booking.command.CancelCommand;
import cse.oom.team14.booking.command.CheckInCommand;
import cse.oom.team14.booking.command.CheckOutCommand;
import cse.oom.team14.booking.command.CleanCommand;
import cse.oom.team14.booking.command.Command;
import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.booking.command.GoOutCommand;
import cse.oom.team14.booking.command.ReserveCommand;
import cse.oom.team14.common.singleton.DataManager;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.seat.model.Member;
import cse.oom.team14.seat.model.MemberRegistry;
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
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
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
    private final CommandManager commandManager = new CommandManager(this::writeCommandLog);
    private MemberRegistry memberRegistry;
    private OrderBook orderBook;
    private OrderPanel orderPanel;
    private Seat selectedSeat;
    private JLabel selectedLabel;
    private JTextArea logArea;
    private JLabel saveLabel;

    public StudyCafeFrame() {
        super("무인 스터디카페 좌석 및 음료 예약 시스템");
        setLayout(new BorderLayout());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        loadData();
        buildCenterTabs();
        buildControlBar();
        buildLogAndLegend();
        refreshAll();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveData("종료");
            }
        });
    }

    private void loadData() {
        DataManager dm = DataManager.getInstance();

        List<Seat> loadedSeats = List.of();
        try {
            loadedSeats = dm.loadSeats();
        } catch (Exception e) {
            System.out.println("좌석 load 실패 (처음 실행이면 정상): " + e.getMessage());
        }
        if (loadedSeats != null && !loadedSeats.isEmpty()) {
            seats.addAll(loadedSeats);
        } else {
            for (int i = 1; i <= 6; i++) seats.add(new Seat(i, 1, 1));
            for (int i = 7; i <= 12; i++) seats.add(new Seat(i, 1, 2));
        }
        if (!seats.isEmpty()) selectedSeat = seats.get(0);

        List<Member> loadedMembers = List.of();
        try {
            loadedMembers = dm.loadMembers();
        } catch (Exception e) {
            System.out.println("회원 load 실패 (처음 실행이면 정상): " + e.getMessage());
        }
        memberRegistry = new MemberRegistry(loadedMembers);

        List<Order> loadedOrders = List.of();
        try {
            loadedOrders = dm.loadOrders();
        } catch (Exception e) {
            System.out.println("주문 load 실패 (처음 실행이면 정상): " + e.getMessage());
        }
        orderBook = new OrderBook(loadedOrders);
    }

    private void saveData(String reason) {
        DataManager dm = DataManager.getInstance();
        try {
            dm.saveSeats(seats);
            dm.saveMembers(memberRegistry.getMembers());
            dm.saveOrders(orderBook.getOrders());
            saveLabel.setText("저장 완료 (" + reason + ", " + java.time.LocalTime.now() + ") — data/ 폴더");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "저장 실패: " + ex.getMessage());
        }
    }

    
    private void writeCommandLog(String line) {
        try {
            DataManager.getInstance().appendCommandLog(line);
        } catch (IOException e) {
            System.err.println("명령 이력 저장 실패: " + e.getMessage());
        }
    }

    private void buildCenterTabs() {
        JPanel gridPanel = new JPanel(new GridLayout(1, 2, 12, 6));
        gridPanel.setBorder(BorderFactory.createTitledBorder("좌석 현황"));
        gridPanel.add(zonePanel("A구역(1~6)", 1));
        gridPanel.add(zonePanel("B구역(7~12)", 2));

        orderPanel = new OrderPanel(orderBook, memberRegistry, this::runCommand, () -> saveData("회원 등록"));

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
                refreshAll();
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

        selectedLabel = new JLabel("좌석을 클릭하세요");
        selectedLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        bottom.add(selectedLabel, BorderLayout.NORTH);

        JPanel seatActions = new JPanel(new GridLayout(1, 7, 6, 6));
        seatActions.add(commandButton("예약하기", ReserveCommand::new));
        seatActions.add(commandButton("입실하기", CheckInCommand::new));
        seatActions.add(commandButton("외출하기", GoOutCommand::new));
        seatActions.add(commandButton("복귀하기", BackCommand::new));
        seatActions.add(commandButton("퇴실하기", CheckOutCommand::new));
        seatActions.add(commandButton("청소완료", CleanCommand::new));
        seatActions.add(commandButton("예약취소", CancelCommand::new));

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

    
    private JButton commandButton(String label, Function<Seat, Command> factory) {
        return plainButton(label, () -> {
            if (selectedSeat == null) {
                JOptionPane.showMessageDialog(this, "먼저 좌석을 선택하세요.");
                return;
            }
            runCommand(factory.apply(selectedSeat));
        });
    }

    private JButton plainButton(String label, Runnable action) {
        JButton button = new JButton(label);
        button.setFocusPainted(false);
        button.addActionListener(e -> action.run());
        return button;
    }

    private void runCommand(Command command) {
        try {
            commandManager.execute(command);
            logLine(command.getDescription() + " 완료");
            afterChange();
        } catch (IllegalStateException ex) {
            logLine(command.getDescription() + " 실패: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void doUndo() {
        if (!commandManager.canUndo()) {
            JOptionPane.showMessageDialog(this, "되돌릴 내역이 없습니다.");
            return;
        }
        try {
            Command undone = commandManager.undo();
            logLine(undone.getDescription() + " 되돌리기 완료");
        } catch (IllegalStateException ex) {
            logLine("되돌리기 실패: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
        afterChange();
    }

    private void doRedo() {
        if (!commandManager.canRedo()) {
            JOptionPane.showMessageDialog(this, "다시 실행할 내역이 없습니다.");
            return;
        }
        try {
            Command redone = commandManager.redo();
            logLine(redone.getDescription() + " 다시 실행 완료");
        } catch (IllegalStateException ex) {
            logLine("다시 실행 실패: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
        afterChange();
    }

    private void doReset() {
        for (Seat seat : seats) {
            seat.changeState(EmptyState.INSTANCE);
        }
        commandManager.clear();
        selectedSeat = seats.isEmpty() ? null : seats.get(0);
        logLine("좌석 초기화 (되돌리기/다시실행 이력도 비움)");
        refreshAll();
        saveData("초기화");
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
            legend.add(new JLabel(state.getName(), new ColorIcon(state.getColor()), SwingConstants.LEFT));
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

    private void refreshAll() {
        for (SeatButton button : buttons) {
            button.refresh();
        }
        orderPanel.refresh();
        if (selectedSeat != null) {
            selectedLabel.setText("선택: " + selectedSeat.getDisplayName()
                    + "  상태: " + selectedSeat.getStateName());
        }
    }

    
    private static final class ColorIcon implements Icon {
        private static final int SIZE = 14;
        private final Color color;

        ColorIcon(Color color) { this.color = color; }

        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(color);
            g.fillRect(x, y, SIZE, SIZE);
            g.setColor(Color.DARK_GRAY);
            g.drawRect(x, y, SIZE - 1, SIZE - 1);
        }
        @Override public int getIconWidth() { return SIZE; }
        @Override public int getIconHeight() { return SIZE; }
    }
}
