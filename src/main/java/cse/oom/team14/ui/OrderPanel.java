package cse.oom.team14.ui;

import cse.oom.team14.booking.command.CancelOrderCommand;
import cse.oom.team14.booking.command.Command;
import cse.oom.team14.booking.command.FinishPreparingCommand;
import cse.oom.team14.booking.command.PickUpCommand;
import cse.oom.team14.booking.command.PlaceOrderCommand;
import cse.oom.team14.booking.command.StartPreparingCommand;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.seat.model.Member;
import cse.oom.team14.seat.model.MemberRegistry;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

public class OrderPanel extends JPanel {
    private final OrderBook orderBook;
    private final MemberRegistry memberRegistry;
    private final Consumer<Command> commandRunner;
    private final Runnable onMembersChanged;

    private final JComboBox<Member> memberCombo = new JComboBox<>();
    private final JComboBox<Drink> drinkCombo = new JComboBox<>(Drink.values());
    private final DefaultListModel<Order> listModel = new DefaultListModel<>();
    private final JList<Order> orderList = new JList<>(listModel);

    public OrderPanel(OrderBook orderBook, MemberRegistry memberRegistry,
                      Consumer<Command> commandRunner, Runnable onMembersChanged) {
        super(new BorderLayout(8, 8));
        this.orderBook = orderBook;
        this.memberRegistry = memberRegistry;
        this.commandRunner = commandRunner;
        this.onMembersChanged = onMembersChanged;

        setBorder(BorderFactory.createTitledBorder("음료 주문"));
        memberCombo.setRenderer(new MemberRenderer());
        orderList.setCellRenderer(new OrderRenderer());
        orderList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        add(buildOrderBar(), BorderLayout.NORTH);
        add(new JScrollPane(orderList), BorderLayout.CENTER);
        add(buildActionBar(), BorderLayout.SOUTH);
        refresh();
    }

    private JPanel buildOrderBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.add(new JLabel("회원"));
        bar.add(memberCombo);
        JButton register = new JButton("회원 등록");
        register.addActionListener(e -> registerMember());
        bar.add(register);
        bar.add(new JLabel("음료"));
        bar.add(drinkCombo);
        JButton place = new JButton("주문하기");
        place.addActionListener(e -> placeOrder());
        bar.add(place);
        return bar;
    }

    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new GridLayout(1, 4, 6, 6));
        bar.setBorder(BorderFactory.createTitledBorder("선택한 주문 작업"));
        bar.add(orderActionButton("제조 시작", StartPreparingCommand::new));
        bar.add(orderActionButton("제조 완료", FinishPreparingCommand::new));
        bar.add(orderActionButton("수령", PickUpCommand::new));
        bar.add(orderActionButton("주문 취소", CancelOrderCommand::new));
        return bar;
    }

    private JButton orderActionButton(String label, Function<Order, Command> factory) {
        JButton button = new JButton(label);
        button.setFocusPainted(false);
        button.addActionListener(e -> {
            Order selected = orderList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "먼저 주문을 선택하세요.");
                return;
            }
            commandRunner.accept(factory.apply(selected));
        });
        return button;
    }

    private void placeOrder() {
        Member member = (Member) memberCombo.getSelectedItem();
        if (member == null) {
            JOptionPane.showMessageDialog(this, "먼저 회원을 등록하거나 선택하세요.");
            return;
        }
        Drink drink = (Drink) drinkCombo.getSelectedItem();
        Order order = orderBook.createOrder(member, drink);
        commandRunner.accept(new PlaceOrderCommand(orderBook, order));
    }

    private void registerMember() {
        JTextField id = new JTextField(12);
        JTextField name = new JTextField(12);
        JTextField phone = new JTextField(12);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("회원 ID"));
        form.add(id);
        form.add(new JLabel("이름"));
        form.add(name);
        form.add(new JLabel("전화번호"));
        form.add(phone);

        int result = JOptionPane.showConfirmDialog(this, form, "회원 등록",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;
        if (id.getText().isBlank() || phone.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "회원 ID와 전화번호는 필수입니다.");
            return;
        }
        try {
            Member member = new Member(id.getText().trim(), name.getText().trim(), phone.getText().trim());
            memberRegistry.register(member);
            onMembersChanged.run();
            refresh();
            memberRegistry.find(member.getMemberId()).ifPresent(memberCombo::setSelectedItem);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    
    public void refresh() {
        Member selectedMember = (Member) memberCombo.getSelectedItem();
        memberCombo.removeAllItems();
        for (Member m : memberRegistry.getMembers()) {
            memberCombo.addItem(m);
        }
        if (selectedMember != null) {
            memberRegistry.find(selectedMember.getMemberId()).ifPresent(memberCombo::setSelectedItem);
        }

        Order selectedOrder = orderList.getSelectedValue();
        listModel.clear();
        for (Order o : orderBook.getOrders()) {
            listModel.addElement(o);
        }
        if (selectedOrder != null) {
            for (int i = 0; i < listModel.size(); i++) {
                if (listModel.get(i).getOrderId() == selectedOrder.getOrderId()) {
                    orderList.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private static final class MemberRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            String text = "회원을 등록하세요";
            if (value instanceof Member m) {
                String name = (m.getName() == null || m.getName().isBlank()) ? m.getMemberId() : m.getName();
                text = name + " (" + m.getPhone() + ")";
            }
            return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
        }
    }

    private static final class OrderRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Order o) {
                label.setText(String.format("#%d   %s   ·   %s   %,d원   [%s]",
                        o.getOrderId(), o.getMemberName(), o.getDrink().getLabel(), o.getPrice(), o.getStateName()));
                if (!isSelected) label.setForeground(o.getStateColor());
            }
            return label;
        }
    }
}
