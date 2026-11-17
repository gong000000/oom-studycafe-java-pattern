package cse.oom.team14.ui;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.common.CafeOperations;
import cse.oom.team14.common.CafeSession;
import cse.oom.team14.common.command.Command;
import cse.oom.team14.common.command.CommandAction;
import cse.oom.team14.common.command.CommandBus;
import cse.oom.team14.common.command.CommandListener;
import cse.oom.team14.common.command.CommitHook;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberService;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationRegistry;
import cse.oom.team14.notification.Recipient;
import cse.oom.team14.notification.Subscription;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.order.StockService;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRejectedException;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.seat.model.Seat;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class StudyCafeFrame extends JFrame {
    private static final String NOTIFICATION_TAB_TITLE = "알림";

    private final CafeSession cafe;
    private final BookingService bookingService;
    private final CommandBus commandManager;
    private final OrderService orderService;
    private final StockService stockService;
    private final CafeOperations operations;
    private final MemberService memberService;
    private final NotificationRegistry subject;
    private final SessionBar sessionBar;
    private final SeatBoardPanel seatBoard;
    private final SeatActionPanel seatActions;
    private final NotificationPanel notificationPanel;
    private final StockPanel stockPanel;
    private final ActivityLogPanel activityLog;
    private final OrderPanel orderPanel;
    private final JTabbedPane tabs = new JTabbedPane();

    private Seat selectedSeat;
    private Member session;
    private Subscription unsubscribe;
    private CommandListener commandListener;

    public StudyCafeFrame(CafeSession cafe, BookingService bookingService, CommandBus commandManager,
                          OrderService orderService, StockService stockService, CafeOperations operations,
                          MemberService memberService, PriceList prices, NotificationRegistry subject) {
        super("무인 스터디카페 좌석 및 음료 예약 시스템");
        this.cafe = Objects.requireNonNull(cafe);
        this.bookingService = Objects.requireNonNull(bookingService);
        this.commandManager = Objects.requireNonNull(commandManager);
        this.orderService = Objects.requireNonNull(orderService);
        this.stockService = Objects.requireNonNull(stockService);
        this.operations = Objects.requireNonNull(operations);
        this.memberService = Objects.requireNonNull(memberService);
        this.subject = Objects.requireNonNull(subject);
        this.orderPanel = new OrderPanel(orderService, this::guarded);
        this.sessionBar = new SessionBar(new SessionBar.Actions() {
            @Override public void login() { guarded(StudyCafeFrame.this::login); }
            @Override public void registerMember() { guarded(StudyCafeFrame.this::registerMember); }
            @Override public void logout() { changeSession(null); }
            @Override public void activateLegacyMember() { guarded(StudyCafeFrame.this::activateLegacyMember); }
        });
        this.seatBoard = new SeatBoardPanel(cafe.seats(), this::selectSeat);
        this.seatActions = new SeatActionPanel(Objects.requireNonNull(prices), new SeatActionPanel.Actions() {
            @Override public void reserve() { doReserve(); }
            @Override public void cancel() { doCancel(); }
            @Override public void extend() { doExtend(); }
            @Override public void checkIn() { bookingService.checkIn(requireMember().getMemberId(), requireSeat()); }
            @Override public void goOut() { bookingService.goOut(requireMember().getMemberId(), requireSeat()); }
            @Override public void back() { bookingService.back(requireMember().getMemberId(), requireSeat()); }
            @Override public void checkOut() { bookingService.checkOut(requireMember().getMemberId(), requireSeat()); }
            @Override public void clean() { requireManager(); bookingService.clean(requireSeat()); }
            @Override public void recoverLegacySeat() { requireManager(); bookingService.recoverLegacySeat(requireSeat()); }
            @Override public void undo() { requireLogin(); commandManager.undo(); }
            @Override public void redo() { requireLogin(); commandManager.redo(); }
            @Override public void save() { requireManager(); saveData("수동"); }
            @Override public void resetSeats() { requireManager(); bookingService.resetSeats(cafe.seats()); }
        }, this::guarded, this::refreshQuote);
        this.notificationPanel = new NotificationPanel(() -> guarded(this::clearNotifications));
        this.stockPanel = new StockPanel((drink, quantity) ->
                guarded(() -> adjustStock(drink, quantity)));
        this.activityLog = new ActivityLogPanel();

        setLayout(new BorderLayout());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        add(sessionBar, BorderLayout.NORTH);
        buildTabs();
        add(seatActions, BorderLayout.SOUTH);
        add(activityLog, BorderLayout.EAST);
        registerCommandListeners();
        changeSession(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                try {
                    saveData("종료");
                } catch (CommitHook.SaveFailure ex) {
                    JOptionPane.showMessageDialog(StudyCafeFrame.this, ex.getMessage());
                }
                changeSession(null);
            }
            @Override public void windowClosed(WindowEvent event) {
                closeSubscription();
                if (commandListener != null) commandManager.removeListener(commandListener);
            }
        });
    }

    private void buildTabs() {
        tabs.addTab("좌석", seatBoard);
        tabs.addTab("음료 주문", orderPanel);
        tabs.addTab(NOTIFICATION_TAB_TITLE, notificationPanel);
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedComponent() == notificationPanel) {
                tabs.setTitleAt(tabs.getSelectedIndex(), NOTIFICATION_TAB_TITLE);
            }
        });
        add(tabs, BorderLayout.CENTER);
    }

    private void selectSeat(Seat seat) {
        selectedSeat = seat;
        seatBoard.select(seat);
        refreshSeatDetails();
        refreshQuote();
    }

    private void changeSession(Member member) {
        closeSubscription();
        commandManager.clear();
        session = member;
        boolean manager = member != null && member.isAdmin();
        sessionBar.setMember(member);
        orderPanel.setUser(member);
        seatActions.setMember(member);
        seatActions.setSaveText(" ");
        tabs.setTitleAt(tabs.indexOfComponent(notificationPanel), NOTIFICATION_TAB_TITLE);
        notificationPanel.setClearEnabled(member != null);
        activityLog.clear();
        activityLog.setLogVisible(manager);
        selectedSeat = null;
        seatActions.setSelected("좌석을 클릭하세요", " ");
        if (manager) {
            if (tabs.indexOfComponent(stockPanel) < 0) tabs.addTab("재고 현황", stockPanel);
        } else {
            tabs.remove(stockPanel);
        }
        if (session != null) {
            Recipient recipient = manager ? Recipient.Admin.INSTANCE : new Recipient.Member(member.getMemberId());
            unsubscribe = subject.subscribe(recipient, notification -> onNotification(member, notification));
        }
        refreshAll();
        refreshNotifications(null);
    }

    private void closeSubscription() {
        if (unsubscribe != null) {
            unsubscribe.close();
            unsubscribe = null;
        }
        session = null;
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
            Member member = memberService.authenticate(id.getText().trim(), secret);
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
            Member member = memberService.register(id.getText().trim(), name.getText().trim(),
                    phone.getText().trim(), secret);
            try {
                saveData("회원 등록");
            } catch (IllegalStateException ex) {
                memberService.rollbackRegistration(member);
                throw ex;
            }
        } finally {
            Arrays.fill(secret, '\0');
        }
        JOptionPane.showMessageDialog(this, "회원으로 등록되었습니다. 로그인하세요.");
    }

    private void activateLegacyMember() {
        requireManager();
        Member administrator = session;
        JTextField id = new JTextField(12);
        JPasswordField password = new JPasswordField(12);
        JPasswordField confirmation = new JPasswordField(12);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "확인한 기존 회원 ID", id);
        addField(form, "회원이 입력할 새 비밀번호", password);
        addField(form, "새 비밀번호 확인", confirmation);
        int result = showForm(form, "기존 회원 활성화");
        char[] secret = password.getPassword();
        char[] repeated = confirmation.getPassword();
        password.setText("");
        confirmation.setText("");
        try {
            if (result != JOptionPane.OK_OPTION || session != administrator || !isDisplayable()) return;
            if (!Arrays.equals(secret, repeated)) {
                throw new IllegalArgumentException("새 비밀번호와 확인 값이 일치하지 않습니다.");
            }
            cafe.activateLegacyMember(administrator, id.getText().trim(), secret);
        } catch (IOException ex) {
            seatActions.setSaveText("저장 실패");
            throw new CommitHook.SaveFailure("기존 회원 활성화 저장 실패: " + ex.getMessage(), ex);
        } finally {
            Arrays.fill(secret, '\0');
            Arrays.fill(repeated, '\0');
        }
        seatActions.setSaveText("저장 완료 (기존 회원 활성화)");
        JOptionPane.showMessageDialog(this, "기존 회원 ID로 로그인할 수 있습니다.");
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

    private Member requireLogin() {
        if (session == null) throw new IllegalStateException("로그인하세요.");
        return session;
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

    private void doReserve() {
        String memberId = requireMember().getMemberId();
        Seat seat = requireSeat();
        BookingBar bar = seatActions.bookingBar();
        int hours = bar.hours().orElseThrow(() -> new IllegalStateException("이용 시간을 선택하세요."));
        TimeRange period = bar.period(hours);
        TicketSelection selection = bar.selection(memberId, hours, period);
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
        Member originalSession = session;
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

    private void clearNotifications() {
        try {
            operations.clearNotifications(requireLogin());
            refreshNotifications(null);
            seatActions.setSaveText("알림 정리 완료 (" + LocalTime.now(BookingBar.STORE_ZONE) + ")");
        } catch (IOException ex) {
            throw new CommitHook.SaveFailure("알림 정리에 실패했습니다: " + ex.getMessage(), ex);
        }
    }

    private void adjustStock(Drink drink, int quantity) {
        stockService.adjust(drink, quantity);
        stockPanel.refresh(stockService.stock(), orderService.lowStockThreshold());
        stockPanel.setStatus("재고 변경 완료");
        seatActions.setSaveText("재고 변경 완료 (" + LocalTime.now(BookingBar.STORE_ZONE) + ")");
    }

    private void saveData(String reason) {
        try {
            operations.save();
            seatActions.setSaveText("저장 완료 (" + reason + ", " + LocalTime.now(BookingBar.STORE_ZONE) + ")");
        } catch (IOException ex) {
            seatActions.setSaveText("저장 실패");
            throw new CommitHook.SaveFailure("저장 실패: " + ex.getMessage(), ex);
        }
    }

    private void registerCommandListeners() {
        commandListener = new CommandListener() {
            @Override public void onExecuted(Command command) { report(command.getDescription() + " 완료"); }
            @Override public void onUndone(Command command) { report(command.getDescription() + " 되돌리기 완료"); }
            @Override public void onRedone(Command command) { report(command.getDescription() + " 다시 실행 완료"); }
            @Override
            public void onFailed(CommandAction action, Command command, RuntimeException cause) {
                if (cause instanceof CommitHook.SaveFailure) seatActions.setSaveText("저장 실패");
                activityLog.append(command.getDescription() + " " + action.label() + " 실패: " + cause.getMessage());
            }
        };
        commandManager.addListener(commandListener);
    }

    private void report(String message) {
        activityLog.append(message);
        seatActions.setSaveText("저장 완료 (" + LocalTime.now(BookingBar.STORE_ZONE) + ")");
        refreshAll();
    }

    private void refreshSeatDetails() {
        if (selectedSeat == null) {
            seatActions.setSelected("좌석을 클릭하세요", " ");
            return;
        }
        String surcharge = selectedSeat.getSurchargeWon() > 0
                ? ", +" + selectedSeat.getSurchargeWon() + "원" : "";
        String text = "선택: " + selectedSeat.getDisplayName()
                + " [" + selectedSeat.getTypeName() + " " + selectedSeat.getCapacity() + "인" + surcharge + "]"
                + "  상태: " + selectedSeat.getStateName();
        String reservationText = " ";
        if (session != null) {
            Member member = session;
            reservationText = bookingService.find(selectedSeat)
                    .filter(r -> member.isAdmin() || r.memberId().equals(member.getMemberId()))
                    .map(r -> formatTime(r.period().start()) + " ~ " + formatTime(r.period().end())
                            + " / " + r.memberId())
                    .orElse(" ");
        }
        seatActions.setSelected(text, reservationText);
    }

    private void refreshQuote() {
        BookingBar bar = seatActions.bookingBar();
        Integer hours = bar.hours().orElse(null);
        if (hours == null || selectedSeat == null || session == null || session.isAdmin()) {
            seatActions.showQuote("예상 요금: -");
            return;
        }
        String memberId = session.getMemberId();
        try {
            TimeRange period = bar.period(hours);
            PricingQuote quote = bookingService.quote(selectedSeat, period, bar.selection(memberId, hours, period));
            seatActions.showQuote("예상 요금: " + quote.seatFeeWon() + "원 (" + quote.policyName() + ")");
        } catch (PricingRejectedException | IllegalArgumentException ex) {
            seatActions.showQuote("예상 요금: -");
        }
    }

    private void onNotification(Member recipientSession, Notification notification) {
        SwingUtilities.invokeLater(() -> {
            if (session != recipientSession || !isDisplayable()) return;
            refreshNotifications(notification);
        });
    }

    private void refreshNotifications(Notification newAlert) {
        if (session == null) {
            notificationPanel.setNotifications(List.of());
            notificationPanel.setStatus("로그인하세요");
            return;
        }
        List<Notification> notifications = session.isAdmin()
                ? cafe.adminNotifications() : cafe.notificationsForMember(session.getMemberId());
        notificationPanel.setNotifications(notifications);
        if (newAlert != null && notifications.contains(newAlert)) {
            notificationPanel.setStatus("새 알림: " + newAlert.message());
            if (tabs.getSelectedComponent() != notificationPanel) {
                tabs.setTitleAt(tabs.indexOfComponent(notificationPanel), "알림 (새 알림)");
            }
        } else {
            notificationPanel.setStatus("알림 " + notifications.size() + "건");
        }
    }

    private void refreshStock() {
        stockPanel.refresh(orderService.stock(), orderService.lowStockThreshold());
    }

    private void refreshAll() {
        if (cafe.seats().isEmpty()) {
            selectedSeat = null;
        } else if (selectedSeat == null || !cafe.seats().contains(selectedSeat)) {
            selectedSeat = cafe.seats().get(0);
        }
        seatBoard.refresh();
        if (selectedSeat != null) seatBoard.select(selectedSeat);
        refreshSeatDetails();
        orderPanel.refresh();
        refreshStock();
        refreshQuote();
    }

    private void guarded(Runnable action) {
        try {
            action.run();
        } catch (PricingRejectedException | IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private static String formatTime(Instant instant) {
        return BookingBar.STORE_TIME.format(instant.atZone(BookingBar.STORE_ZONE));
    }
}
