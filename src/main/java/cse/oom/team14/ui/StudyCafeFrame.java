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
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

public class StudyCafeFrame extends JFrame {
    private final List<Seat> seats = new ArrayList<>();
    private final List<SeatButton> buttons = new ArrayList<>();
    private final CommandManager commandManager = new CommandManager();
    private Seat selectedSeat;
    private JLabel selectedLabel;
    private JTextArea logArea;
    private JLabel saveLabel;

    public StudyCafeFrame() {
        super("무인 스터디카페 좌석 및 음료 예약 시스템");
        setLayout(new BorderLayout());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        loadOrCreateSeats();
        buildSeatGrid();
        buildControlBar();
        buildLogAndLegend();
        refreshAll();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveSeats("종료");
            }
        });
    }

    private void loadOrCreateSeats() {
        DataManager dm = DataManager.getInstance();
        List<Seat> loaded = List.of();
        try {
            loaded = dm.loadSeats();
        } catch (Exception e) {
            System.out.println("load 실패 (처음 실행이면 정상): " + e.getMessage());
        }
        if (loaded != null && !loaded.isEmpty()) {
            seats.addAll(loaded);
        } else {
            for (int i = 1; i <= 6; i++) seats.add(new Seat(i, 1, 1));
            for (int i = 7; i <= 12; i++) seats.add(new Seat(i, 1, 2));
        }
        if (!seats.isEmpty()) selectedSeat = seats.get(0);
    }

    private void buildSeatGrid() {
        JPanel gridPanel = new JPanel(new GridLayout(1, 2, 12, 6));
        gridPanel.setBorder(BorderFactory.createTitledBorder("좌석 현황"));
        gridPanel.add(zonePanel("A구역(1~6)", 1));
        gridPanel.add(zonePanel("B구역(7~12)", 2));
        add(new JScrollPane(gridPanel), BorderLayout.CENTER);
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

        JPanel actions = new JPanel(new GridLayout(2, 5, 6, 6));
        actions.add(commandButton("예약하기", ReserveCommand::new));
        actions.add(commandButton("입실하기", CheckInCommand::new));
        actions.add(commandButton("외출하기", GoOutCommand::new));
        actions.add(commandButton("복귀하기", BackCommand::new));
        actions.add(commandButton("퇴실하기", CheckOutCommand::new));
        actions.add(commandButton("청소완료", CleanCommand::new));
        actions.add(commandButton("예약취소", CancelCommand::new));
        actions.add(plainButton("되돌리기(Undo)", this::doUndo));
        actions.add(plainButton("저장하기", () -> saveSeats("수동")));
        actions.add(plainButton("초기화", this::doReset));
        bottom.add(actions, BorderLayout.CENTER);

        saveLabel = new JLabel("저장 파일: data/seats.dat");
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
            afterChange();
        } catch (IllegalStateException ex) {
            logLine("되돌리기 실패: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void doReset() {
        for (Seat seat : seats) {
            seat.changeState(new EmptyState());
        }
        commandManager.clear();
        selectedSeat = seats.isEmpty() ? null : seats.get(0);
        logLine("좌석 초기화");
        refreshAll();
        saveSeats("초기화");
    }

    private void saveSeats(String reason) {
        try {
            DataManager.getInstance().saveSeats(seats);
            saveLabel.setText("저장 완료 (" + reason + ", " + java.time.LocalTime.now() + ") — data/seats.dat");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "저장 실패: " + ex.getMessage());
        }
    }

    private void buildLogAndLegend() {
        JPanel east = new JPanel(new BorderLayout());
        east.setBorder(BorderFactory.createTitledBorder("실행 기록"));
        logArea = new JTextArea(8, 28);
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        east.add(new JScrollPane(logArea), BorderLayout.CENTER);

        JPanel legend = new JPanel(new GridLayout(0, 1, 2, 2));
        legend.setBorder(BorderFactory.createTitledBorder("범례"));
        List<SeatState> legendStates = List.of(
                new EmptyState(), new ReservedState(), new OccupiedState(),
                new AwayState(), new CleaningState());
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
        saveSeats("자동");
    }

    private void refreshAll() {
        for (SeatButton button : buttons) {
            button.refresh();
        }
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
