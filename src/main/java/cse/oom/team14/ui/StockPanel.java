package cse.oom.team14.ui;

import cse.oom.team14.order.model.Drink;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;

/** 관리자 재고 현황과 재고 변경 화면이다. */
final class StockPanel extends JPanel {
    private final JTextArea area = textArea();
    private final JComboBox<Drink> drink = new JComboBox<>(Drink.values());
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(0, 0, Integer.MAX_VALUE, 1));
    private final JLabel status = new JLabel(" ");
    private final BiConsumer<Drink, Integer> onAdjust;
    private Map<Drink, Integer> current = new EnumMap<>(Drink.class);
    private int threshold = 0;

    StockPanel(BiConsumer<Drink, Integer> onAdjust) {
        super(new BorderLayout(4, 4));
        if (onAdjust == null) throw new IllegalArgumentException("onAdjust must not be null");
        this.onAdjust = onAdjust;
        setBorder(BorderFactory.createTitledBorder("재고 현황"));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        controls.add(new JLabel("음료"));
        drink.setRenderer(new DrinkRenderer());
        controls.add(drink);
        controls.add(new JLabel("수량"));
        controls.add(quantity);
        JButton apply = new JButton("재고 변경");
        apply.addActionListener(e -> {
            try {
                quantity.commitEdit();
            } catch (java.text.ParseException ex) {
                setStatus("수량은 0 이상의 정수로 입력하세요.");
                return;
            }
            onAdjust.accept((Drink) drink.getSelectedItem(), (Integer) quantity.getValue());
        });
        controls.add(apply);
        add(controls, BorderLayout.NORTH);
        add(new JScrollPane(area), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        drink.addActionListener(e -> syncQuantity());
    }

    void refresh(Map<Drink, Integer> stock, int threshold) {
        this.current = new EnumMap<>(Drink.class);
        if (stock != null) this.current.putAll(stock);
        this.threshold = threshold;
        StringBuilder message = new StringBuilder("재고 부족 기준 ").append(threshold).append("개 이하\n");
        for (Drink item : Drink.values()) {
            int count = current.getOrDefault(item, 0);
            message.append(item.getMenuLabel()).append("  ").append(count).append("개");
            if (count <= threshold) message.append("  [부족]");
            message.append('\n');
        }
        area.setText(message.toString());
        area.setCaretPosition(0);
        syncQuantity();
    }

    void setStatus(String text) {
        status.setText(text == null || text.isBlank() ? " " : text);
    }

    private void syncQuantity() {
        Drink selected = (Drink) drink.getSelectedItem();
        if (selected != null) quantity.setValue(current.getOrDefault(selected, 0));
    }

    private static final class DrinkRenderer extends javax.swing.DefaultListCellRenderer {
        @Override
        public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                                                               boolean isSelected, boolean cellHasFocus) {
            javax.swing.JLabel label = (javax.swing.JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);
            if (value instanceof Drink drink) label.setText(drink.getMenuLabel());
            return label;
        }
    }

    private static JTextArea textArea() {
        JTextArea area = new JTextArea(10, 30);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }
}
