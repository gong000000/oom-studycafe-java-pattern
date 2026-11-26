package cse.oom.team14.ui;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.common.CafeSession;
import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandAction;
import cse.oom.team14.core.command.CommandBus;
import cse.oom.team14.core.command.CommandListener;
import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberService;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationRegistry;
import cse.oom.team14.order.OrderService;
import cse.oom.team14.order.StockService;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRejectedException;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.seat.model.Seat;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/** 전체 Swing 화면과 탭·세션·Command 리스너를 조립한다. */
public class StudyCafeFrame extends JFrame {
    private static final String NOTIFICATION_TAB_TITLE = "알림";

    private final CafeSession cafe;
    private final BookingService bookingService;
    private final CommandBus commandManager;
    private final OrderService orderService;
    private final StockService stockService;
    private final MemberService memberService;
    private final SessionBar sessionBar;
    private final SeatBoardPanel seatBoard;
    private final SeatActionPanel seatActions;
    private final NotificationPanel notificationPanel;
    private final StockPanel stockPanel;
    private final ActivityLogPanel activityLog;
    private final OrderPanel orderPanel;
    private final PaymentPanel paymentPanel;
    private final SalesPanel salesPanel;
    private final HistoryPanel historyPanel;
    private final JTabbedPane tabs = new JTabbedPane();

    private Seat selectedSeat;
    private final SessionSubscription sessionSubscription;
    private CommandListener commandListener;
    private final ZoneId zone;

    public StudyCafeFrame(CafeUiServices services, String cafeName, String setupName, ZoneId zone) {
        super((cafeName == null || cafeName.isBlank() ? "스터디카페" : cafeName.trim())
                + (setupName == null || setupName.isBlank() ? "" : " [" + setupName + "]")
                + " 좌석 및 음료 예약 시스템");
        if (zone == null) throw new IllegalArgumentException("zone must not be null");
        this.zone = zone;
        this.cafe = Objects.requireNonNull(services).cafe();
        this.bookingService = services.booking();
        this.commandManager = services.commands();
        this.orderService = services.orders();
        this.stockService = services.stock();
        this.memberService = services.members();
        NotificationRegistry subject = services.notifications();
        this.sessionSubscription = new SessionSubscription(subject);
        this.orderPanel = new OrderPanel(orderService, this::guarded);
        this.paymentPanel = new PaymentPanel(services.payments(), services.passes(), services.pointCharges(),
                services.prices(), zone, this::guarded, text -> {
                    JTextArea receipt = new JTextArea(text, 18, 60);
                    receipt.setEditable(false);
                    receipt.setLineWrap(true);
                    receipt.setWrapStyleWord(true);
                    receipt.setCaretPosition(0);
                    JOptionPane.showMessageDialog(this, new JScrollPane(receipt),
                            "결제 영수증", JOptionPane.INFORMATION_MESSAGE);
                });
        this.salesPanel = new SalesPanel(services.sales(), zone);
        this.historyPanel = new HistoryPanel(services.booking(), services.payments(), cafe.reservationHistory(),
                cafe.seats(), zone, this::guarded);
        this.sessionBar = new SessionBar(new SessionBar.Actions() {
            @Override public void login() { guarded(StudyCafeFrame.this::login); }
            @Override public void registerMember() { guarded(StudyCafeFrame.this::registerMember); }
            @Override public void logout() { changeSession(null); }
        });
        this.seatBoard = new SeatBoardPanel(cafe.building(), this::selectSeat);
        this.seatActions = new SeatActionPanel(Objects.requireNonNull(services.prices()), zone, new SeatActionPanel.Actions() {
            @Override public void reserve() { doReserve(); }
            @Override public void cancel() { doCancel(); }
            @Override public void extend() { doExtend(); }
            @Override public void checkIn() { bookingService.checkIn(requireMember().getMemberId(), requireSeat()); }
            @Override public void goOut() { bookingService.goOut(requireMember().getMemberId(), requireSeat()); }
            @Override public void back() { bookingService.back(requireMember().getMemberId(), requireSeat()); }
            @Override public void checkOut() { bookingService.checkOut(requireMember().getMemberId(), requireSeat()); }
            @Override public void clean() { requireManager(); bookingService.clean(requireSeat()); }
            @Override public void undo() { requireManager(); commandManager.undo(); }
            @Override public void redo() { requireManager(); commandManager.redo(); }
            @Override public void save() { requireManager(); saveData("수동"); }
            @Override public void resetSeats() { requireManager(); bookingService.resetSeats(cafe.seats()); }
        }, this::guarded, this::refreshQuote);
        this.notificationPanel = new NotificationPanel(zone, () -> guarded(this::clearNotifications));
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
        tabs.addTab("결제", paymentPanel);
        tabs.addTab("예약 내역", historyPanel);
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
        sessionSubscription.change(member, notification -> onNotification(member, notification));
        commandManager.clear();
        boolean manager = member != null && member.isAdmin();
        sessionBar.setMember(member);
        orderPanel.setUser(member);
        paymentPanel.setUser(member);
        salesPanel.setUser(member);
        historyPanel.setUser(member);
        seatActions.setMember(member);
        seatActions.setSaveText(" ");
        tabs.setTitleAt(tabs.indexOfComponent(notificationPanel), NOTIFICATION_TAB_TITLE);
        notificationPanel.setClearEnabled(member != null);
        activityLog.clear();
        activityLog.setLogVisible(manager);
        selectedSeat = null;
        seatActions.setSelected("좌석을 클릭하세요", " ", null);
        if (manager) {
            if (tabs.indexOfComponent(stockPanel) < 0) tabs.addTab("재고 현황", stockPanel);
            if (tabs.indexOfComponent(salesPanel) < 0) tabs.addTab("매출", salesPanel);
        } else {
            tabs.remove(stockPanel);
            tabs.remove(salesPanel);
        }
        refreshAll();
        refreshNotifications(null);
    }

    private void closeSubscription() {
        sessionSubscription.close();
    }

    private void login() {
        Member member = MemberDialogs.login(this, memberService);
        if (member != null) changeSession(member);
    }

    private void registerMember() {
        Member member = MemberDialogs.register(this, memberService);
        if (member == null) return;
        try {
            saveData("회원 등록");
        } catch (IllegalStateException ex) {
            memberService.rollbackRegistration(member);
            throw ex;
        }
        JOptionPane.showMessageDialog(this, "회원으로 등록되었습니다. 로그인하세요.");
    }

    private Member requireLogin() {
        Member member = sessionSubscription.member();
        if (member == null) throw new IllegalStateException("로그인하세요.");
        return member;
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
        Member originalSession = sessionSubscription.member();
        String value = JOptionPane.showInputDialog(this, "연장할 시간을 분 단위로 입력하세요.");
        if (value == null || sessionSubscription.member() != originalSession || !isDisplayable()) return;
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
            cafe.clearNotifications(requireLogin());
            refreshNotifications(null);
            seatActions.setSaveText("알림 정리 완료 (" + LocalTime.now(zone) + ")");
        } catch (IOException ex) {
            throw new CommitHook.SaveFailure("알림 정리에 실패했습니다: " + ex.getMessage(), ex);
        }
    }

    private void adjustStock(Drink drink, int quantity) {
        stockService.adjust(drink, quantity);
        stockPanel.refresh(stockService.stock(), orderService.lowStockThreshold());
        stockPanel.setStatus("재고 변경 완료");
        seatActions.setSaveText("재고 변경 완료 (" + LocalTime.now(zone) + ")");
    }

    private void saveData(String reason) {
        try {
            cafe.save();
            seatActions.setSaveText("저장 완료 (" + reason + ", " + LocalTime.now(zone) + ")");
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
                seatActions.setHistoryState(commandManager.canUndo(), commandManager.canRedo());
            }
        };
        commandManager.addListener(commandListener);
    }

    private void report(String message) {
        activityLog.append(message);
        seatActions.setSaveText("저장 완료 (" + LocalTime.now(zone) + ")");
        refreshAll();
    }

    private void refreshSeatDetails() {
        if (selectedSeat == null) {
            seatActions.setSelected("좌석을 클릭하세요", " ", null);
            return;
        }
        String surcharge = selectedSeat.getSurchargeWon() > 0
                ? ", +" + selectedSeat.getSurchargeWon() + "원" : "";
        String text = "선택: " + selectedSeat.getDisplayName()
                + " [" + selectedSeat.getTypeName() + " " + selectedSeat.getCapacity() + "인" + surcharge + "]"
                + "  상태: " + selectedSeat.getStateName();
        String reservationText = " ";
        if (sessionSubscription.member() != null) {
            Member member = sessionSubscription.member();
            reservationText = bookingService.find(selectedSeat)
                    .filter(r -> member.isAdmin() || r.memberId().equals(member.getMemberId()))
                    .map(r -> formatTime(r.period().start()) + " ~ " + formatTime(r.period().end())
                            + " / " + r.memberId())
                    .orElse(" ");
        }
        seatActions.setSelected(text, reservationText, selectedSeat);
    }

    private void refreshQuote() {
        BookingBar bar = seatActions.bookingBar();
        Integer hours = bar.hours().orElse(null);
        if (hours == null || selectedSeat == null || sessionSubscription.member() == null
                || sessionSubscription.member().isAdmin()) {
            seatActions.showQuote("예상 요금: -");
            return;
        }
        String memberId = sessionSubscription.member().getMemberId();
        try {
            TimeRange period = bar.period(hours);
            PricingQuote quote = bookingService.quote(memberId, selectedSeat, period,
                    bar.selection(memberId, hours, period));
            seatActions.showQuote("예상 요금: " + quote.seatFeeWon() + "원 (" + quote.policyName() + ")");
        } catch (PricingRejectedException | IllegalArgumentException ex) {
            seatActions.showQuote("예상 요금: -");
        }
    }

    private void onNotification(Member recipientSession, Notification notification) {
        SwingUtilities.invokeLater(() -> {
            if (sessionSubscription.member() != recipientSession || !isDisplayable()) return;
            refreshNotifications(notification);
        });
    }

    private void refreshNotifications(Notification newAlert) {
        if (sessionSubscription.member() == null) {
            notificationPanel.setNotifications(List.of());
            notificationPanel.setStatus("로그인하세요");
            return;
        }
        Member member = sessionSubscription.member();
        List<Notification> notifications = member.isAdmin()
                ? cafe.adminNotifications() : cafe.notificationsForMember(member.getMemberId());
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

/** 현재 세션의 좌석·주문·결제·알림 화면을 갱신한다. */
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
        paymentPanel.refresh();
        historyPanel.refresh();
        salesPanel.refresh();
        refreshStock();
        refreshQuote();
        seatActions.setHistoryState(commandManager.canUndo(), commandManager.canRedo());
    }

    private void guarded(Runnable action) {
        try {
            action.run();
        } catch (PricingRejectedException | IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private String formatTime(Instant instant) {
        return BookingBar.STORE_TIME.format(instant.atZone(zone));
    }
}
