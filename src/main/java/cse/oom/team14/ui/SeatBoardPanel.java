package cse.oom.team14.ui;

import cse.oom.team14.seat.model.Building;
import cse.oom.team14.seat.model.Floor;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatComponent;
import cse.oom.team14.seat.model.Zone;
import cse.oom.team14.seat.state.SeatStatus;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

final class SeatBoardPanel extends JPanel {
    private enum Filter {
        ALL(null),
        EMPTY(SeatStatus.EMPTY),
        RESERVED(SeatStatus.RESERVED),
        OCCUPIED(SeatStatus.OCCUPIED),
        AWAY(SeatStatus.AWAY),
        CLEANING(SeatStatus.CLEANING);

        private final SeatStatus status;

        Filter(SeatStatus status) {
            this.status = status;
        }

        @Override
        public String toString() {
            return status == null ? "전체" : status.label();
        }

        boolean matches(Seat seat) {
            return status == null || seat.hasStatus(status);
        }
    }

    private final List<Seat> seats;
    private final Building building;
    private final Consumer<Seat> onSelect;
    private final JComboBox<Filter> filter = new JComboBox<>(Filter.values());
    private final JComboBox<Integer> floorFilter = new JComboBox<>();
    private final JTextField search = new JTextField(9);
    private final JLabel count = new JLabel();
    private final JPanel board = new JPanel(new GridLayout(0, 2, 12, 6));
    private final Map<Seat, SeatButton> buttons = new LinkedHashMap<>();
    private Seat selected;

    SeatBoardPanel(List<Seat> seats, Consumer<Seat> onSelect) {
        super(new BorderLayout(6, 6));
        if (seats == null) throw new IllegalArgumentException("seats must not be null");
        if (onSelect == null) throw new IllegalArgumentException("onSelect must not be null");
        this.seats = seats;
        this.building = Building.from(seats);
        this.onSelect = onSelect;

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        tools.add(new JLabel("층"));
        floorFilter.addItem(null);
        building.getFloors().forEach(floor -> floorFilter.addItem(floor.getNumber()));
        floorFilter.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                label.setText(value == null ? "전체 층" : value + "F");
                return label;
            }
        });
        tools.add(floorFilter);
        tools.add(new JLabel("상태"));
        tools.add(filter);
        tools.add(new JLabel("검색"));
        tools.add(search);
        tools.add(count);
        add(tools, BorderLayout.NORTH);
        add(new JScrollPane(board), BorderLayout.CENTER);

        floorFilter.addActionListener(e -> rebuild());
        filter.addActionListener(e -> rebuild());
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { rebuild(); }
            @Override public void removeUpdate(DocumentEvent e) { rebuild(); }
            @Override public void changedUpdate(DocumentEvent e) { rebuild(); }
        });
        rebuild();
    }

    void refresh() {
        rebuild();
    }

    void select(Seat seat) {
        selected = seat;
        buttons.forEach((candidate, button) -> button.setSelected(candidate == seat));
    }

    private void rebuild() {
        board.removeAll();
        buttons.clear();
        int shown = 0;
        for (Floor floor : building.getFloors()) {
            for (Zone zone : floor.getZones()) {
                List<Seat> visible = zone.seats().stream().filter(this::matches).toList();
                if (visible.isEmpty()) continue;
                board.add(zonePanel(zone.getName() + "  (" + emptyRatio(zone) + ")", visible));
                shown += visible.size();
            }
        }
        if (shown == 0) board.add(new JLabel("조건에 맞는 좌석이 없습니다."));
        count.setText("표시 " + shown + " / 전체 " + seats.size() + "  ·  " + emptyRatio(building));
        board.revalidate();
        board.repaint();
    }

    private static String emptyRatio(SeatComponent component) {
        return "빈좌석 " + component.statusCounts().get(SeatStatus.EMPTY) + "/" + component.seatCount();
    }

    private JPanel zonePanel(String title, List<Seat> visible) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        JPanel grid = new JPanel(new GridLayout(0, 2, 6, 6));
        for (Seat seat : visible) {
            SeatButton button = new SeatButton(seat);
            button.setSelected(seat == selected);
            button.addActionListener(e -> {
                selected = seat;
                buttons.forEach((candidate, candidateButton) ->
                        candidateButton.setSelected(candidate == seat));
                onSelect.accept(seat);
            });
            buttons.put(seat, button);
            grid.add(button);
        }
        panel.add(grid, BorderLayout.CENTER);
        return panel;
    }

    private boolean matches(Seat seat) {
        Integer selectedFloor = (Integer) floorFilter.getSelectedItem();
        if (selectedFloor != null && seat.getFloor() != selectedFloor) return false;
        Filter selectedFilter = (Filter) filter.getSelectedItem();
        if (selectedFilter != null && !selectedFilter.matches(seat)) return false;
        String query = search.getText().trim().toLowerCase();
        if (query.isEmpty()) return true;
        return seat.getDisplayName().toLowerCase().contains(query)
                || seat.getSeatKey().toLowerCase().contains(query)
                || seat.getTypeName().toLowerCase().contains(query);
    }
}
