package cse.oom.team14.ui;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.common.CafeSession;
import cse.oom.team14.common.command.Command;
import cse.oom.team14.common.command.CommandAction;
import cse.oom.team14.common.command.CommandListener;
import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.ReservationSubject;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRejectedException;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.seat.model.Seat;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class StudyCafeFrame extends JFrame {
    private record LoginSession(Member member) {
    }

    private final CafeSession cafe;
    private final BookingService bookingService;
    private final CommandManager commandManager;
    private final OrderService orderService;
    private final ReservationSubject subject;
    private final BookingBar bookingBar;
    private final OrderPanel orderPanel;
    private final List<SeatButton> buttons = new ArrayList<>();
    private final List<JButton> memberActions = new ArrayList<>();
    private final List<JButton> managerActions = new ArrayList<>();
    private final List<JButton> loginActions = new ArrayList<>();
    private final JLabel accountLabel = new JLabel();
    private final JLabel selectedLabel = new JLabel("좌석을 클릭하세요");
    private final JLabel reservationLabel = new JLabel(" ");
    private final JLabel saveLabel = new JLabel(" ");
    private final JButton loginButton = new JButton("로그인");
    private final JButton registerButton = new JButton("회원 등록");
    private final JButton logoutButton = new JButton("로그아웃");
    private final JTextArea logArea = textArea(8, 28);
    private final JScrollPane logScroll = new JScrollPane(logArea);
    private final JTextArea notificationArea = textArea(10, 45);
    private final JTextArea stockArea = textArea(10, 30);
    private final JScrollPane stockPanel = new JScrollPane(stockArea);
    private final JTabbedPane tabs = new JTabbedPane();

    private Seat selectedSeat;
    private LoginSession session;
    private Runnable unsubscribe;

    public StudyCafeFrame(CafeSession cafe, BookingService bookingService, CommandManager commandManager,
                          OrderService orderService, PriceList prices, ReservationSubject subject) {
        super("무인 스터디카페 좌석 및 음료 예약 시스템");
        this.cafe = Objects.requireNonNull(cafe);
        this.bookingService = Objects.requireNonNull(bookingService);
        this.commandManager = Objects.requireNonNull(commandManager);
        this.orderService = Objects.requireNonNull(orderService);
        this.subject = Objects.requireNonNull(subject);
        this.bookingBar = new BookingBar(Objects.requireNonNull(prices), this::refreshQuote);
        this.orderPanel = new OrderPanel(orderService, this::guarded);
        setLayout(new BorderLayout());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        add(buildSessionBar(), BorderLayout.NORTH);
        buildCenterTabs();
        buildControlBar();
        buildLogAndLegend();
        registerCommandListeners();
        changeSession(null);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { changeSession(null); }
            @Override public void windowClosed(WindowEvent event) { closeSubscription(); }
        });
    }

    private JPanel buildSessionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        loginButton.addActionListener(e -> guarded(this::login));
        registerButton.addActionListener(e -> guarded(this::registerMember));
        logoutButton.addActionListener(e -> changeSession(null));
        bar.add(accountLabel);
        bar.add(loginButton);
        bar.add(registerButton);
        bar.add(logoutButton);
        return bar;
    }

    private void login() {
        JTextField id = new JTextField(12);
        JPasswordField password = new JPasswordField(12);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "회원 또는 관리자 ID", id);
        addField(form, "비밀번호", password);
        int result = showForm(form, "로그인");
        char[] secret = password.getPassword();
        password.setText("");
        try {
            if (result != JOptionPane.OK_OPTION) return;
            Member member = cafe.members().authenticate(id.getText().trim(), secret)
                    .orElseThrow(() -> new IllegalArgumentException("ID 또는 비밀번호를 확인하세요."));
            changeSession(member);
        } finally {
            Arrays.fill(secret, '\0');
        }
    }

    private void registerMember() {
        JTextField id = new JTextField(12);
        JTextField name = new JTextField(12);
        JTextField phone = new JTextField(12);
        JPasswordField password = new JPasswordField(12);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "회원 ID", id);
        addField(form, "이름", name);
        addField(form, "전화번호", phone);
        addField(form, "비밀번호 (8자 이상)", password);
        int result = showForm(form, "회원 등록");
        char[] secret = password.getPassword();
        password.setText("");
        try {
            if (result != JOptionPane.OK_OPTION) return;
            Member member = Member.registered(id.getText().trim(), name.getText().trim(),
                    phone.getText().trim(), secret);
            cafe.members().register(member);
            try {
                saveData("회원 등록");
            } catch (IllegalStateException ex) {
                cafe.members().remove(member);
                throw ex;
            }
        } finally {
            Arrays.fill(secret, '\0');
        }
        JOptionPane.showMessageDialog(this, "회원으로 등록되었습니다. 로그인하세요.");
    }

    private static void addField(JPanel form, String label, JTextField field) {
        JLabel caption = new JLabel(label);
        caption.setLabelFor(field);
        form.add(caption);
        form.add(field);
    }

    private int showForm(JPanel form, String title) {
        return JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
    }

    private void changeSession(Member member) {
        closeSubscription();
        commandManager.clear();
        session = member == null ? null : new LoginSession(member);
        boolean manager = member != null && member.isAdmin();
        boolean customer = member != null && !manager;
        accountLabel.setText(member == null ? "로그인이 필요합니다"
                : (manager ? "매장 관리자: " : "회원: ") + member.getMemberId());
        loginButton.setEnabled(member == null);
        registerButton.setEnabled(member == null);
        logoutButton.setEnabled(member != null);
        setActionsEnabled(memberActions, customer);
        setActionsEnabled(managerActions, manager);
        setActionsEnabled(loginActions, member != null);
        selectedSeat = null;
        bookingBar.setBookingEnabled(customer);
        orderPanel.setUser(member);
        logArea.setText("");
        logScroll.setVisible(manager);
        saveLabel.setText(" ");
        if (manager) {
            tabs.addTab("재고 현황", stockPanel);
        } else {
            tabs.remove(stockPanel);
            stockArea.setText("");
        }
        if (session != null) {
            LoginSession subscriptionSession = session;
            Runnable refresh = () -> SwingUtilities.invokeLater(() -> {
                if (session == subscriptionSession && isDisplayable()) refreshNotifications();
            });
            unsubscribe = manager ? subject.subscribeAdmin(event -> refresh.run())
                    : subject.subscribeMember(member.getMemberId(), event -> refresh.run());
        }
        refreshAll();
        refreshNotifications();
    }

    private void closeSubscription() {
        if (unsubscribe != null) {
            unsubscribe.run();
            unsubscribe = null;
        }
        session = null;
    }

    private static void setActionsEnabled(List<JButton> actions, boolean enabled) {
        actions.forEach(button -> button.setEnabled(enabled));
    }

    private Member requireLogin() {
        if (session == null) throw new IllegalStateException("로그인하세요.");
        return session.member();
    }

    private Member requireMember() {
        Member member = requireLogin();
        if (member.isAdmin()) throw new IllegalStateException("회원 계정으로 로그인하세요.");
        return member;
    }

    private void requireManager() {
        if (!requireLogin().isAdmin()) throw new IllegalStateException("매장 관리자만 사용할 수 있습니다.");
    }

    private Seat requireSeat() {
        if (selectedSeat == null) throw new IllegalStateException("좌석을 선택하세요.");
        return selectedSeat;
    }

    private void buildCenterTabs() {
        JPanel gridPanel = new JPanel(new GridLayout(1, 2, 12, 6));
        gridPanel.setBorder(BorderFactory.createTitledBorder("좌석 현황"));
        gridPanel.add(zonePanel("A구역(1~6)", 1));
        gridPanel.add(zonePanel("B구역(7~12)", 2));
        tabs.addTab("좌석", new JScrollPane(gridPanel));
        tabs.addTab("음료 주문", orderPanel);
        tabs.addTab("알림", new JScrollPane(notificationArea));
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
        selectedLabel.setFont(new Font("SansSerif", Font.BOLD, 14));

        JPanel selection = new JPanel(new GridLayout(0, 1));
        selection.add(selectedLabel);
        selection.add(reservationLabel);
        JPanel north = new JPanel(new BorderLayout(8, 4));
        north.add(selection, BorderLayout.WEST);
        north.add(bookingBar, BorderLayout.EAST);
        bottom.add(north, BorderLayout.NORTH);

        JPanel seatActions = new JPanel(new GridLayout(1, 0, 6, 6));
        addAction(seatActions, memberActions, "예약하기", this::doReserve);
        addAction(seatActions, memberActions, "입실하기",
                () -> bookingService.checkIn(requireMember().getMemberId(), requireSeat()));
        addAction(seatActions, memberActions, "외출하기",
                () -> bookingService.goOut(requireMember().getMemberId(), requireSeat()));
        addAction(seatActions, memberActions, "복귀하기",
                () -> bookingService.back(requireMember().getMemberId(), requireSeat()));
        addAction(seatActions, memberActions, "퇴실하기",
                () -> bookingService.checkOut(requireMember().getMemberId(), requireSeat()));
        addAction(seatActions, loginActions, "예약취소", this::doCancel);
        addAction(seatActions, loginActions, "연장", this::doExtend);
        addAction(seatActions, managerActions, "청소완료", () -> {
            requireManager();
            bookingService.clean(requireSeat());
        });

        JPanel globalActions = new JPanel(new GridLayout(1, 4, 6, 6));
        addAction(globalActions, loginActions, "되돌리기(Undo)", () -> {
            requireLogin();
            commandManager.undo();
        });
        addAction(globalActions, loginActions, "다시실행(Redo)", () -> {
            requireLogin();
            commandManager.redo();
        });
        addAction(globalActions, managerActions, "저장하기", () -> {
            requireManager();
            saveData("수동");
        });
        addAction(globalActions, managerActions, "좌석 초기화", () -> {
            requireManager();
            bookingService.resetSeats(cafe.seats());
        });

        JPanel actions = new JPanel(new GridLayout(2, 1, 6, 6));
        actions.add(seatActions);
        actions.add(globalActions);
        bottom.add(actions, BorderLayout.CENTER);
        bottom.add(saveLabel, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);
    }

    private void addAction(JPanel panel, List<JButton> actions, String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> guarded(action));
        panel.add(button);
        actions.add(button);
    }

    private void doReserve() {
        String memberId = requireMember().getMemberId();
        Seat seat = requireSeat();
        int hours = bookingBar.hours().orElseThrow(() -> new IllegalStateException("이용 시간을 선택하세요."));
        TimeRange period = bookingBar.period(hours);
        TicketSelection selection = bookingBar.selection(memberId, hours, period);
        bookingService.reserve(memberId, seat, period, selection);
    }

    private void doCancel() {
        Member member = requireLogin();
        Seat seat = requireSeat();
        if (member.isAdmin()) {
            bookingService.cancelAsAdmin(seat);
        } else {
            bookingService.cancel(member.getMemberId(), seat);
        }
    }

    private void doExtend() {
        Member member = requireLogin();
        Seat seat = requireSeat();
        LoginSession originalSession = session;
        String value = JOptionPane.showInputDialog(this, "연장할 시간을 분 단위로 입력하세요.");
        if (value == null || session != originalSession || !isDisplayable()) return;
        int minutes;
        try {
            minutes = Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("연장할 시간은 분 단위의 정수로 입력하세요.");
        }
        if (member.isAdmin()) {
            bookingService.extendAsAdmin(seat, minutes);
        } else {
            bookingService.extend(member.getMemberId(), seat, minutes);
        }
    }

    private void saveData(String reason) {
        try {
            cafe.save();
            saveLabel.setText("저장 완료 (" + reason + ", " + LocalTime.now(BookingBar.STORE_ZONE) + ")");
        } catch (IOException ex) {
            saveLabel.setText("저장 실패");
            throw new CommandManager.SaveFailure(ex);
        }
    }

    private void registerCommandListeners() {
        commandManager.addListener(new CommandListener() {
            @Override public void onExecuted(Command command) { report(command.getDescription() + " 완료"); }
            @Override public void onUndone(Command command) { report(command.getDescription() + " 되돌리기 완료"); }
            @Override public void onRedone(Command command) { report(command.getDescription() + " 다시 실행 완료"); }

            @Override
            public void onFailed(CommandAction action, Command command, RuntimeException cause) {
                if (cause instanceof CommandManager.SaveFailure) saveLabel.setText("저장 실패");
                logLine(command.getDescription() + " " + action.label() + " 실패: " + cause.getMessage());
            }
        });
    }

    private void report(String message) {
        logLine(message);
        saveLabel.setText("저장 완료 (" + LocalTime.now(BookingBar.STORE_ZONE) + ")");
        refreshAll();
    }

    private void buildLogAndLegend() {
        JPanel east = new JPanel(new BorderLayout());
        logScroll.setBorder(BorderFactory.createTitledBorder("실행 기록"));
        east.add(logScroll, BorderLayout.CENTER);
        east.add(new SeatLegendPanel(), BorderLayout.SOUTH);
        add(east, BorderLayout.EAST);
    }

    private void logLine(String message) {
        if (session != null && session.member().isAdmin()) logArea.append(message + "\n");
    }

    private static JTextArea textArea(int rows, int columns) {
        JTextArea area = new JTextArea(rows, columns);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    private static String formatTime(java.time.Instant instant) {
        return BookingBar.STORE_TIME.format(instant.atZone(BookingBar.STORE_ZONE));
    }

    private void refreshSeats() {
        for (SeatButton button : buttons) button.refresh();
        selectedLabel.setText(selectedSeat == null ? "좌석을 클릭하세요"
                : "선택: " + selectedSeat.getDisplayName() + " [" + selectedSeat.getTypeName() + "]  상태: " + selectedSeat.getStateName());
        reservationLabel.setText(" ");
        if (session != null && selectedSeat != null) {
            Member member = session.member();
            bookingService.find(selectedSeat)
                    .filter(r -> member.isAdmin() || r.memberId().equals(member.getMemberId()))
                    .ifPresent(r -> reservationLabel.setText(
                            formatTime(r.period().start()) + " ~ " + formatTime(r.period().end())));
        }
        refreshQuote();
    }

    private void refreshQuote() {
        Integer hours = bookingBar.hours().orElse(null);
        if (hours == null || selectedSeat == null || session == null || session.member().isAdmin()) {
            bookingBar.showQuote("예상 요금: -");
            return;
        }
        String memberId = session.member().getMemberId();
        try {
            TimeRange period = bookingBar.period(hours);
            PricingQuote quote = bookingService.quote(selectedSeat, period,
                    bookingBar.selection(memberId, hours, period));
            bookingBar.showQuote("예상 요금: " + quote.seatFeeWon() + "원 (" + quote.policyName() + ")");
        } catch (PricingRejectedException | IllegalArgumentException ex) {
            bookingBar.showQuote("예상 요금: -");
        }
    }

    private void refreshNotifications() {
        if (session == null) {
            notificationArea.setText("알림을 확인하려면 로그인하세요.");
            return;
        }
        Member member = session.member();
        List<Notification> notifications = member.isAdmin() ? cafe.adminNotifications()
                : cafe.notificationsForMember(member.getMemberId());
        StringBuilder message = new StringBuilder();
        for (Notification notification : notifications.reversed()) {
            message.append(formatTime(notification.occurredAt())).append("  ")
                    .append(notification.message()).append('\n');
        }
        notificationArea.setText(message.isEmpty() ? "새 알림이 없습니다." : message.toString());
        notificationArea.setCaretPosition(0);
    }

    private void refreshStock() {
        if (session == null || !session.member().isAdmin()) return;
        Map<Drink, Integer> quantities = orderService.stock();
        StringBuilder message = new StringBuilder("재고 부족 기준 ")
                .append(orderService.lowStockThreshold()).append("개 이하\n");
        for (Drink drink : Drink.values()) {
            message.append(drink.getLabel()).append("  ")
                    .append(quantities.getOrDefault(drink, 0)).append("개\n");
        }
        stockArea.setText(message.toString());
        stockArea.setCaretPosition(0);
    }

    private void refreshAll() {
        if (cafe.seats().isEmpty()) {
            selectedSeat = null;
        } else if (selectedSeat == null) {
            selectedSeat = cafe.seats().get(0);
        }
        refreshSeats();
        orderPanel.refresh();
        refreshStock();
    }

    private void guarded(Runnable action) {
        try {
            action.run();
        } catch (PricingRejectedException | IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }
}
