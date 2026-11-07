package cse.oom.team14.ui;

import cse.oom.team14.booking.command.CancelCommand;
import cse.oom.team14.booking.command.Command;
import cse.oom.team14.booking.command.ReserveCommand;
import cse.oom.team14.common.singleton.DataManager;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.EmptyState;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public class StudyCafeFrame extends JFrame {
    private final List<Seat> seats = new ArrayList<>();
    private final List<SeatButton> buttons = new ArrayList<>();
    private final Deque<Command> history = new ArrayDeque<>();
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
        actions.add(actionButton("예약하기", this::doReserve));
        actions.add(actionButton("입실하기", () -> doAction("입실", () -> selectedSeat.checkIn())));
        actions.add(actionButton("외출하기", () -> doAction("외출", () -> selectedSeat.goOut())));
        actions.add(actionButton("복귀하기", () -> doAction("복귀", () -> selectedSeat.back())));
        actions.add(actionButton("퇴실하기", () -> doAction("퇴실", () -> selectedSeat.checkOut())));
        actions.add(actionButton("청소완료", () -> doAction("청소완료", () -> selectedSeat.clean())));
        actions.add(actionButton("예약취소", this::doCancel));
        actions.add(actionButton("되돌리기(Undo)", this::doUndo));
        actions.add(actionButton("저장하기", () -> saveSeats("수동")));
        actions.add(actionButton("초기화", this::doReset));
        bottom.add(actions, BorderLayout.CENTER);

        saveLabel = new JLabel("저장 파일: data/seats.dat");
        bottom.add(saveLabel, BorderLayout.SOUTH);

        add(bottom, BorderLayout.SOUTH);
    }

    private JButton actionButton(String label, Runnable action) {
        JButton button = new JButton(label);
        button.setFocusPainted(false);
        button.addActionListener(e -> {
            if (selectedSeat == null) {
                JOptionPane.showMessageDialog(this, "먼저 좌석을 선택하세요.");
                return;
            }
            action.run();
        });
        return button;
    }

    private void doReserve() {
        ReserveCommand command = new ReserveCommand(selectedSeat);
        try {
            command.execute();
            history.push(command);
            logLine(selectedSeat + " — 예약 완료");
        } catch (IllegalStateException ex) {
            logLine(selectedSeat + " — 예약 실패: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
        afterChange();
    }

    private void doCancel() {
        CancelCommand command = new CancelCommand(selectedSeat);
        try {
            command.execute();
            history.push(command);
            logLine(selectedSeat + " — 예약 취소");
        } catch (IllegalStateException ex) {
            logLine(selectedSeat + " — 취소 실패: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
        afterChange();
    }

    private void doUndo() {
        if (history.isEmpty()) {
            JOptionPane.showMessageDialog(this, "되돌릴 내역이 없습니다.");
            return;
        }
        Command command = history.pop();
        command.undo();
        logLine("되돌리기 실행: " + command.getClass().getSimpleName());
        afterChange();
    }

    private void doAction(String label, Runnable action) {
        try {
            action.run();
            logLine(selectedSeat + " — " + label + " 완료");
        } catch (IllegalStateException ex) {
            logLine(selectedSeat + " — " + label + " 실패: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
        afterChange();
    }

    private void doReset() {
        for (Seat seat : seats) {
            seat.changeState(new EmptyState());
        }
        history.clear();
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

        JLabel legend = new JLabel("<html>"
                + "<font color='black'>■</font> 빈좌석(흰) "
                + "<font color='orange'>■</font> 예약(노랑) "
                + "<font color='green'>■</font> 사용중(초록)<br>"
                + "<font color='orange'>■</font> 외출(주황) "
                + "<font color='gray'>■</font> 퇴실정리중(회)</html>");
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
            String zoneName = (selectedSeat.getZone() == 1) ? "A" : "B";
            selectedLabel.setText("선택: " + selectedSeat.getFloor() + "F " + zoneName
                    + "-" + selectedSeat.getSeatNumber()
                    + "  상태: " + selectedSeat.getStateName());
        }
    }
}
