package cse.oom.team14.ui;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.option.OrderOption;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;

/** 음료 주문·주문 상태 처리 화면이다. */
public class OrderPanel extends JPanel {
    private final OrderService orderService;
    private final Consumer<Runnable> guard;
    private final JComboBox<Drink> drinkCombo = new JComboBox<>(Drink.values());
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1));
    private final DefaultListModel<Order> listModel = new DefaultListModel<>();
    private final JList<Order> orderList = new JList<>(listModel);
    private final JButton place = new JButton("주문하기");
    private final JCheckBox monitor = new JCheckBox(OrderOption.MONITOR.label());
    private final JCheckBox keyboard = new JCheckBox(OrderOption.SILENT_KEYBOARD.label());
    private final JCheckBox unlimited = new JCheckBox(OrderOption.UNLIMITED_DRINK.label());
    private final JButton start;
    private final JButton finish;
    private final JButton pickup;
    private final JButton cancel;
    private Member user;

    public OrderPanel(OrderService orderService, Consumer<Runnable> guard) {
        super(new BorderLayout(8, 8));
        this.orderService = orderService;
        this.guard = guard;

        setBorder(BorderFactory.createTitledBorder("음료 주문"));
        drinkCombo.setRenderer(new DrinkRenderer());
        orderList.setCellRenderer(new OrderRenderer());
        orderList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel orderBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JLabel drinkLabel = new JLabel("음료");
        drinkLabel.setLabelFor(drinkCombo);
        orderBar.add(drinkLabel);
        orderBar.add(drinkCombo);
        JLabel quantityLabel = new JLabel("수량");
        quantityLabel.setLabelFor(quantity);
        orderBar.add(quantityLabel);
        orderBar.add(quantity);
        place.addActionListener(e -> guard.accept(this::placeOrder));
        orderBar.add(place);

        JPanel actionBar = new JPanel(new GridLayout(1, 4, 6, 6));
        actionBar.setBorder(BorderFactory.createTitledBorder("선택한 주문 작업"));
        start = actionButton("제조 시작", true, orderService::startPreparing);
        finish = actionButton("제조 완료", true, orderService::finishPreparing);
        pickup = actionButton("수령", false, orderService::pickUp);
        cancel = actionButton("주문 취소", false, orderService::cancel);
        actionBar.add(start);
        actionBar.add(finish);
        actionBar.add(pickup);
        actionBar.add(cancel);

        JPanel optionsBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        optionsBar.setBorder(BorderFactory.createTitledBorder("이용 옵션"));
        optionsBar.add(monitor);
        optionsBar.add(keyboard);
        optionsBar.add(unlimited);
        JPanel top = new JPanel(new GridLayout(0, 1, 2, 2));
        top.add(orderBar);
        top.add(optionsBar);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(orderList), BorderLayout.CENTER);
        add(actionBar, BorderLayout.SOUTH);
        setUser(null);
    }

    private JButton actionButton(String label, boolean managerOnly, Consumer<Order> action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> guard.accept(() -> {
            Order order = orderList.getSelectedValue();
            if (order == null) throw new IllegalStateException("먼저 주문을 선택하세요.");
            if (!canSee(order) || managerOnly && !user.isAdmin()) {
                throw new IllegalStateException("선택한 주문을 처리할 권한이 없습니다.");
            }
            action.accept(order);
        }));
        return button;
    }

    private void placeOrder() {
        if (user == null || user.isAdmin()) throw new IllegalStateException("회원으로 로그인하세요.");
        try {
            quantity.commitEdit();
        } catch (java.text.ParseException ex) {
            throw new IllegalArgumentException("수량은 1 이상의 정수로 입력하세요.");
        }
        Set<OrderOption> options = EnumSet.noneOf(OrderOption.class);
        if (monitor.isSelected()) options.add(OrderOption.MONITOR);
        if (keyboard.isSelected()) options.add(OrderOption.SILENT_KEYBOARD);
        if (unlimited.isSelected()) options.add(OrderOption.UNLIMITED_DRINK);
        orderService.place(user, (Drink) drinkCombo.getSelectedItem(), (Integer) quantity.getValue(), options);
    }

    void setUser(Member nextUser) {
        user = nextUser;
        boolean member = user != null && !user.isAdmin();
        boolean manager = user != null && user.isAdmin();
        drinkCombo.setSelectedIndex(0);
        drinkCombo.setEnabled(member);
        quantity.setValue(1);
        quantity.setEnabled(member);
        monitor.setSelected(false);
        keyboard.setSelected(false);
        unlimited.setSelected(false);
        monitor.setEnabled(member);
        keyboard.setEnabled(member);
        unlimited.setEnabled(member);
        place.setEnabled(member);
        start.setEnabled(manager);
        finish.setEnabled(manager);
        pickup.setEnabled(user != null);
        cancel.setEnabled(user != null);
        orderList.clearSelection();
        refresh();
    }

    private boolean canSee(Order order) {
        return user != null && (user.isAdmin() || order.getMemberId().equals(user.getMemberId()));
    }

    public void refresh() {
        Order selectedOrder = orderList.getSelectedValue();
        listModel.clear();
        for (Order order : orderService.orders()) {
            if (canSee(order)) listModel.addElement(order);
        }
        if (selectedOrder != null && canSee(selectedOrder)) {
            orderList.setSelectedValue(selectedOrder, true);
        }
    }

    private static final class DrinkRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Drink drink) {
                label.setText(drink.getMenuLabel() + "  ·  " + String.format("%,d", drink.getPrice()) + "원");
            }
            return label;
        }
    }

    private static final class OrderRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Order order) {
                String prefix = order.isReceived() ? "NEW  " : "";
                String options = order.getOptions().isEmpty() ? ""
                        : "   ·   " + order.getOptions().stream().map(OrderOption::label)
                        .sorted().reduce((left, right) -> left + ", " + right).orElse("");
                label.setText(prefix + String.format("#%d   %s   ·   %s × %d%s   %,d원   [%s]",
                        order.getOrderId(), order.getMemberName(), order.getDrink().getLabel(),
                        order.getQuantity(), options, order.getPrice(), order.getStateName()));
                if (!isSelected) label.setForeground(OrderPalette.of(order.getStatus()));
            }
            return label;
        }
    }
}
