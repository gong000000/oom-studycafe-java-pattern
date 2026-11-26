package cse.oom.team14;

import cse.oom.team14.common.CafeSetup;
import cse.oom.team14.common.CafeSetups;
import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.core.command.MacroCommand;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationSubject;
import cse.oom.team14.notification.NotificationType;
import cse.oom.team14.notification.Recipient;
import cse.oom.team14.notification.Subscription;
import cse.oom.team14.order.state.OrderStates;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.PassRedemptionStrategy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingRequest;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.PricingStrategies;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.pricing.WeekendDiscountPolicy;
import cse.oom.team14.seat.model.Building;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatLayout;
import cse.oom.team14.seat.model.Zone;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatOperation;
import cse.oom.team14.seat.state.SeatStates;
import cse.oom.team14.seat.state.SeatStatus;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import cse.oom.team14.seat.model.SeatFactories;
import cse.oom.team14.seat.model.SeatFactory;

class PatternContractTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final PriceList PRICES = StandardPriceList.standard();

    private static TimeRange range(String start, String end) {
        return new TimeRange(LocalDateTime.parse(start).atZone(SEOUL).toInstant(),
                LocalDateTime.parse(end).atZone(SEOUL).toInstant());
    }

    private static final class Step extends AbstractCommand {
        private final String name;
        private final List<String> trace;
        private final boolean fails;

        Step(String name, List<String> trace, boolean fails) {
            this.name = name;
            this.trace = trace;
            this.fails = fails;
        }

        @Override protected void doExecute() {
            if (fails) throw new IllegalStateException(name + " 실패");
            trace.add("do " + name);
        }

        @Override protected void doUndo() {
            trace.add("undo " + name);
        }

        @Override public String getDescription() {
            return name;
        }
    }

    @Test
    void statePatternMakesTheSeatBehaviorFollowTheCurrentState() {
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);

        assertSame(EmptyState.INSTANCE, seat.getState());
        assertTrue(seat.can(SeatOperation.RESERVE));
        assertFalse(seat.can(SeatOperation.CHECK_IN));

        seat.reserve();

        assertSame(SeatStatus.RESERVED, seat.getStatus());
        assertTrue(seat.can(SeatOperation.CHECK_IN));
        assertFalse(seat.can(SeatOperation.CHECK_OUT));

        seat.checkIn();
        seat.goOut();
        seat.back();
        seat.checkOut();
        seat.clean("done");

        assertSame(EmptyState.INSTANCE, seat.getState());
    }

    @Test
    void commandPatternExecutesAndRollsBackAMacroAsOneUnit() {
        List<String> trace = new ArrayList<>();
        CommandManager commands = new CommandManager();
        MacroCommand macro = new MacroCommand("묶음",
                List.of(new Step("first", trace, false), new Step("second", trace, false)));

        commands.execute(macro);
        assertEquals(List.of("do first", "do second"), trace);
        commands.undo();
        assertEquals(List.of("do first", "do second", "undo second", "undo first"), trace);
        commands.redo();
        assertEquals(List.of("do first", "do second", "undo second", "undo first",
                "do first", "do second"), trace);

        List<String> failed = new ArrayList<>();
        MacroCommand failing = new MacroCommand("실패 묶음",
                List.of(new Step("first", failed, false), new Step("second", failed, true)));
        assertThrows(IllegalStateException.class, failing::execute);
        assertEquals(List.of("do first", "undo first"), failed);
    }

    @Test
    void observerPatternDeliversOnlyToMatchingSubscribersAndSupportsUnsubscribe() {
        NotificationSubject subject = new NotificationSubject();
        List<String> memberInbox = new ArrayList<>();
        List<String> adminInbox = new ArrayList<>();
        Subscription member = subject.subscribeMember("m1", notice -> memberInbox.add(notice.id()));
        subject.subscribeAdmin(notice -> adminInbox.add(notice.id()));
        Instant now = Instant.parse("2026-11-22T01:00:00Z");

        subject.publish(new Notification("member-1", NotificationType.RESERVATION_CONFIRMED,
                Recipient.member("m1"), now, "예약 완료"));
        subject.publish(new Notification("admin-1", NotificationType.LOW_STOCK,
                Recipient.admin(), now, "재고 부족"));

        assertEquals(List.of("member-1"), memberInbox);
        assertEquals(List.of("admin-1"), adminInbox);

        member.close();
        subject.publish(new Notification("member-2", NotificationType.CHECK_IN_AVAILABLE,
                Recipient.member("m1"), now, "입실 가능"));

        assertEquals(List.of("member-1"), memberInbox);
        assertEquals(List.of("admin-1"), adminInbox);
    }

    @Test
    void strategyPatternSelectsThePricingAlgorithmFromTheTicketType() {
        PricingService pricing = new PricingService(List.of(new HourlyStrategy(PRICES),
                new PeriodPassStrategy(PRICES), new PassRedemptionStrategy()));
        TimeRange hourlyRange = range("2026-11-10T10:00", "2026-11-10T12:00");
        TimeRange passRange = range("2026-11-10T10:00", "2026-11-10T12:00");

        var hourly = pricing.quote(new PricingRequest(hourlyRange, "1F/A/1",
                new TicketSelection.SingleUse(2)));
        var pass = pricing.quote(new PricingRequest(passRange, "1F/A/1",
                new TicketSelection.PeriodPass("pass-1", 4, passRange)));
        var redemption = pricing.quote(new PricingRequest(passRange, "1F/A/1",
                new TicketSelection.PassRedemption()));

        assertEquals("HOURLY", hourly.strategyId());
        assertEquals(3_000, hourly.seatFeeWon());
        assertEquals("PERIOD_PASS", pass.strategyId());
        assertEquals(120_000, pass.seatFeeWon());
        assertEquals(0, redemption.seatFeeWon());
    }

    @Test
    void decoratorPatternStacksDiscountsWithoutChangingTheBaseFee() {
        var strategy = PricingStrategies.withStackedDiscounts(new HourlyStrategy(PRICES),
                List.of(new WeekendDiscountPolicy(SEOUL, 10)));

        var quote = strategy.calculate(new PricingRequest(
                range("2026-11-14T10:00", "2026-11-14T12:00"), "1F/A/1",
                new TicketSelection.SingleUse(2)));

        assertEquals(2_700, quote.seatFeeWon());
        assertEquals(3_000, quote.originalFeeWon());
    }

    @Test
    void factoryPatternProducesSeatsWithDifferentPolicies() {
        assertTrue(SeatFactory.class.isInterface());
        assertTrue(SeatFactory.class.isAnnotationPresent(FunctionalInterface.class));
        Seat open = SeatFactories.open().createSeat(1, 1, 1);
        Seat focus = SeatFactories.focusRoom().createSeat(2, 1, 1);
        Seat lounge = SeatFactories.lounge().createSeat(3, 2, 2);
        Seat meeting = SeatFactories.meetingRoom().createSeat(4, 3, 1);

        assertEquals(0, open.getSurchargeWon());
        assertEquals(1_000, focus.getSurchargeWon());
        assertEquals(2, lounge.getCapacity());
        assertEquals(6, meeting.getCapacity());
        assertThrows(IllegalArgumentException.class, () -> lounge.validateReservationMinutes(60));
        assertDoesNotThrow(() -> lounge.validateReservationMinutes(120));
    }

    @Test
    void factoryPatternCreatesDifferentPresetProductFamilies() {
        CafeSetup standard = CafeSetups.of("standard", SEOUL);
        CafeSetup exam = CafeSetups.of("exam", SEOUL);

        assertEquals("standard", standard.name());
        assertEquals("exam", exam.name());
        assertNotEquals(standard.priceList().periodPassPrice(4), exam.priceList().periodPassPrice(4));
        assertNotEquals(standard.seatLayout().build().size(), exam.seatLayout().build().size());
    }

    @Test
    void singletonStatesSurviveSerialization() throws Exception {
        List<Object> states = new ArrayList<>();
        states.addAll(SeatStates.all());
        states.addAll(OrderStates.all());
        for (Object state : states) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(state);
            }
            try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
                assertSame(state, in.readObject());
            }
        }
    }

    @Test
    void compositePatternAnswersTheSameQuestionAtEveryLevel() {
        List<Seat> seats = SeatLayout.standard().build();
        Building building = Building.from(seats);
        Zone zone = building.getFloors().get(0).getZones().get(0);

        assertEquals(46, building.seatCount());
        assertEquals(6, zone.count(SeatStatus.EMPTY));
        assertEquals(46, building.seatsMatching(seat -> true).size());

        seats.get(0).reserve();

        assertEquals(5, zone.count(SeatStatus.EMPTY));
        assertEquals(45, building.count(SeatStatus.EMPTY));
    }
}
