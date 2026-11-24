package cse.oom.team14.ui;

import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.pass.PeriodPassBook;
import cse.oom.team14.pass.PeriodPassService;
import cse.oom.team14.payment.BillCalculator;
import cse.oom.team14.payment.CardPaymentProcessor;
import cse.oom.team14.payment.CashPaymentProcessor;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.payment.PointChargeService;
import cse.oom.team14.payment.PointPaymentProcessor;
import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import java.awt.Component;
import java.awt.Container;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaymentPanelTest {
    @Test
    void reselectingCashPreservesReceivedAmount() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture();
            fixture.method.setSelectedItem(PaymentMethod.CASH);
            fixture.cash.setText("5000");
            fixture.method.setSelectedItem(PaymentMethod.CASH);

            assertEquals("5000", fixture.cash.getText());
            fixture.click("결제");
            assertNull(fixture.failure);
            assertEquals(3_000, fixture.book.payments().getFirst().amountWon());
            assertEquals("", fixture.cash.getText());
        });
    }

    @Test
    void cashShortageKeepsTheBillAndInputForRetry() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture();
            fixture.method.setSelectedItem(PaymentMethod.CASH);
            fixture.cash.setText("2999");
            fixture.click("결제");

            assertInstanceOf(IllegalStateException.class, fixture.failure);
            assertTrue(fixture.book.payments().isEmpty());
            assertTrue(fixture.receipts.isEmpty());
            assertEquals(3_000, fixture.payments.bill(fixture.member).totalWon());
            assertEquals("2999", fixture.cash.getText());
            fixture.panel.refresh();
            assertEquals("2999", fixture.cash.getText());

            fixture.cash.setText("3000");
            fixture.click("결제");
            assertNull(fixture.failure);
            assertEquals(1, fixture.book.payments().size());
            assertEquals(1, fixture.receipts.size());
            assertTrue(fixture.payments.bill(fixture.member).isEmpty());
            assertEquals("", fixture.cash.getText());
        });
    }

    @Test
    void cashAcceptsExactOrExcessWithoutIncreasingPaymentAmount() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (String amount : List.of(" 3000 ", "5000")) {
                Fixture fixture = new Fixture();
                fixture.method.setSelectedItem(PaymentMethod.CASH);
                fixture.cash.setText(amount);
                fixture.click("결제");

                assertNull(fixture.failure);
                assertEquals(3_000, fixture.book.payments().getFirst().amountWon());
                assertEquals(10_000, fixture.member.getPointBalanceWon());
                assertEquals("", fixture.cash.getText());
                assertEquals(1, fixture.receipts.size());
                String receipt = fixture.receipts.getFirst();
                assertTrue(receipt.contains("결제 합계: 3,000원"));
                assertTrue(receipt.contains("받은 현금: " + String.format("%,d원", Long.parseLong(amount.trim()))));
                assertTrue(receipt.contains("거스름돈: " + String.format("%,d원", Long.parseLong(amount.trim()) - 3_000)));
            }
        });
    }

    @Test
    void cashRejectsMissingMalformedNegativeAndOverflowAmounts() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture();
            fixture.method.setSelectedItem(PaymentMethod.CASH);
            for (String amount : List.of("", "abc", "1.5", "-1", "0", "9223372036854775808")) {
                fixture.cash.setText(amount);
                fixture.click("결제");

                assertNotNull(fixture.failure, "수령액 " + amount);
                assertTrue(fixture.book.payments().isEmpty());
                assertTrue(fixture.receipts.isEmpty());
                assertEquals(3_000, fixture.payments.bill(fixture.member).totalWon());
                assertEquals(10_000, fixture.member.getPointBalanceWon());
            }
        });
    }

    @Test
    void cardAndPointsIgnoreDisabledCashText() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (PaymentMethod method : List.of(PaymentMethod.CARD, PaymentMethod.POINT)) {
                Fixture fixture = new Fixture();
                fixture.method.setSelectedItem(method);
                assertFalse(fixture.cash.isEnabled());
                fixture.cash.setText("숫자 아님");
                fixture.click("결제");

                assertNull(fixture.failure);
                assertEquals(method, fixture.book.payments().getFirst().method());
                assertEquals(method == PaymentMethod.POINT ? 7_000 : 10_000,
                        fixture.member.getPointBalanceWon());
                assertEquals(1, fixture.receipts.size());
                assertTrue(fixture.receipts.getFirst().contains(method.label()));
                assertFalse(fixture.receipts.getFirst().contains("받은 현금"));
                assertFalse(fixture.receipts.getFirst().contains("거스름돈"));
            }
        });
    }

    @Test
    void cashFieldResetsOnMethodAndSessionChanges() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture();
            assertFalse(fixture.cash.isEnabled());
            fixture.method.setSelectedItem(PaymentMethod.CASH);
            assertTrue(fixture.cash.isEnabled());
            fixture.cash.setText("5000");
            fixture.method.setSelectedItem(PaymentMethod.CARD);
            assertEquals("", fixture.cash.getText());
            assertFalse(fixture.cash.isEnabled());

            fixture.method.setSelectedItem(PaymentMethod.CASH);
            fixture.cash.setText("5000");
            fixture.panel.setUser(null);
            assertEquals("", fixture.cash.getText());
            assertFalse(fixture.cash.isEnabled());
            fixture.panel.setUser(fixture.member);
            assertTrue(fixture.cash.isEnabled());
            fixture.cash.setText("5000");
            fixture.panel.setUser(new Member("m2", "다른 회원", "010-1111-1111"));
            assertEquals("", fixture.cash.getText());
        });
    }

    @Test
    void cashPurchasesUseTheReceivedAmountAndClearItAfterSuccess() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture();
            fixture.method.setSelectedItem(PaymentMethod.CASH);
            fixture.cash.setText("119999");
            fixture.click("정액권 구매");
            assertNotNull(fixture.failure);
            assertTrue(fixture.passes.passes().isEmpty());
            assertTrue(fixture.book.payments().isEmpty());
            assertTrue(fixture.receipts.isEmpty());

            fixture.cash.setText("120000");
            fixture.click("정액권 구매");
            assertNull(fixture.failure);
            assertEquals(1, fixture.passes.passes().size());
            assertEquals("", fixture.cash.getText());
            assertEquals(1, fixture.receipts.size());
            assertTrue(fixture.receipts.getFirst().contains("4주 정액권"));
            assertTrue(fixture.receipts.getFirst().contains("결제 합계: 120,000원"));
            assertTrue(fixture.receipts.getFirst().contains(fixture.passes.passes().getFirst().paymentId()));

            fixture.click("포인트 충전");
            assertInstanceOf(IllegalArgumentException.class, fixture.failure);
            fixture.cash.setText("9999");
            fixture.click("포인트 충전");
            assertNotNull(fixture.failure);
            assertEquals(10_000, fixture.member.getPointBalanceWon());
            assertEquals(1, fixture.book.payments().size());
            assertEquals(1, fixture.receipts.size());

            fixture.cash.setText("15000");
            fixture.click("포인트 충전");
            assertNull(fixture.failure);
            assertEquals(20_000, fixture.member.getPointBalanceWon());
            assertEquals(2, fixture.book.payments().size());
            assertEquals("", fixture.cash.getText());
            assertEquals(2, fixture.receipts.size());
            assertTrue(fixture.receipts.getLast().contains("포인트 충전"));
            assertTrue(fixture.receipts.getLast().contains("결제 합계: 10,000원"));
            assertTrue(fixture.receipts.getLast().contains("거스름돈: 5,000원"));
        });
    }

    @Test
    void receiptKeepsEveryPaidItemAfterTheUnpaidListIsCleared() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture();
            fixture.orders.add(new Order(1, "m1", "회원", Drink.LATTE, 2));
            fixture.orders.add(new Order(2, "m1", "회원", Drink.WATER));
            var bill = fixture.payments.bill(fixture.member);

            fixture.click("결제");

            assertNull(fixture.failure);
            assertTrue(fixture.payments.bill(fixture.member).isEmpty());
            assertEquals(1, fixture.receipts.size());
            String receipt = fixture.receipts.getFirst();
            var payment = fixture.book.payments().getFirst();
            assertTrue(receipt.contains("영수증"));
            assertTrue(receipt.contains(payment.id()));
            assertTrue(receipt.contains("m1"));
            assertTrue(receipt.contains("2026-11-23 10:00"));
            assertTrue(receipt.contains(payment.method().label()));
            for (var line : bill.lines()) {
                assertTrue(receipt.contains(line.description()));
                assertTrue(receipt.contains(String.format("%,d원", line.amountWon())));
            }
            assertTrue(receipt.contains("결제 합계: 11,000원"));
            fixture.panel.refresh();
            assertEquals(1, fixture.receipts.size());
        });
    }

    @Test
    void insufficientPointsDoNotDisplayAReceipt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Fixture fixture = new Fixture();
            fixture.member.deductPointsWon(8_000);
            fixture.method.setSelectedItem(PaymentMethod.POINT);

            fixture.click("결제");

            assertInstanceOf(IllegalStateException.class, fixture.failure);
            assertTrue(fixture.receipts.isEmpty());
            assertTrue(fixture.book.payments().isEmpty());
            assertEquals(2_000, fixture.member.getPointBalanceWon());
        });
    }

    @Test
    void saveFailureRollsBackEveryPurchaseWithoutDisplayingAReceipt() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (String button : List.of("결제", "정액권 구매", "포인트 충전")) {
                Fixture fixture = new Fixture(CommandManager.withCommit(() -> phase -> {
                    throw new IllegalStateException("저장 실패");
                }));
                fixture.method.setSelectedItem(PaymentMethod.CASH);
                fixture.cash.setText("1000000");

                fixture.click(button);

                assertInstanceOf(IllegalStateException.class, fixture.failure, button);
                assertTrue(fixture.receipts.isEmpty(), button);
                assertTrue(fixture.book.payments().isEmpty(), button);
                assertTrue(fixture.passes.passes().isEmpty(), button);
                assertEquals(10_000, fixture.member.getPointBalanceWon(), button);
                assertEquals(3_000, fixture.payments.bill(fixture.member).totalWon(), button);
                assertEquals("1000000", fixture.cash.getText(), button);
            }
        });
    }

    private static <T extends Component> List<T> components(Container parent, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) found.add(type.cast(child));
            if (child instanceof Container container) found.addAll(components(container, type));
        }
        return found;
    }

    private static final class Fixture {
        final Member member = new Member("m1", "회원", "010-0000-0000");
        final PaymentBook book = new PaymentBook();
        final PeriodPassBook passes = new PeriodPassBook();
        final OrderBook orders = new OrderBook();
        final List<String> receipts = new ArrayList<>();
        final PaymentService payments;
        final PaymentPanel panel;
        final JComboBox<?> method;
        final JTextField cash;
        RuntimeException failure;

        Fixture() {
            this(new CommandManager());
        }

        Fixture(CommandManager commands) {
            MemberRegistry members = new MemberRegistry();
            members.register(member);
            ZoneId zone = ZoneId.of("Asia/Seoul");
            Instant now = Instant.parse("2026-11-23T01:00:00Z");
            Clock clock = Clock.fixed(now, zone);
            ReservationBook reservations = new ReservationBook();
            reservations.put(new Reservation(member.getMemberId(), "1F/A/1",
                    new TimeRange(now, now.plusSeconds(7_200)), new Charge("HOURLY", "시간제", 3_000)));
            BillCalculator bills = new BillCalculator(reservations, new ReservationHistoryBook(),
                    orders, book, zone);
            payments = new PaymentService(bills, book, members, commands, clock,
                    List.of(new CardPaymentProcessor(), new CashPaymentProcessor(), new PointPaymentProcessor()));
            StandardPriceList prices = StandardPriceList.standard();
            panel = new PaymentPanel(payments,
                    new PeriodPassService(passes, payments, prices, commands, clock),
                    new PointChargeService(payments, commands), prices, zone, action -> {
                        try {
                            action.run();
                        } catch (RuntimeException ex) {
                            failure = ex;
                        }
                    }, receipts::add);
            method = components(panel, JComboBox.class).getFirst();
            JLabel cashLabel = components(panel, JLabel.class).stream()
                    .filter(label -> "받은 현금".equals(label.getText())).findFirst().orElseThrow();
            cash = (JTextField) cashLabel.getLabelFor();
            panel.setUser(member);
        }

        void click(String text) {
            failure = null;
            components(panel, JButton.class).stream().filter(button -> text.equals(button.getText()))
                    .findFirst().orElseThrow().doClick();
        }
    }
}
