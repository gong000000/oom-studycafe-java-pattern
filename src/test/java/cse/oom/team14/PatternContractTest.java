package cse.oom.team14;

import cse.oom.team14.common.CafeConfig;
import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandBus;
import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.notification.NotificationPublisher;
import cse.oom.team14.notification.NotificationRegistry;
import cse.oom.team14.notification.NotificationSubject;
import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.PriceQuoter;
import cse.oom.team14.pricing.DiscountPolicy;
import cse.oom.team14.pricing.PricingStrategy;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeDiscountDecorator;
import cse.oom.team14.seat.model.FocusRoomSeat;
import cse.oom.team14.seat.model.MeetingRoomSeat;
import cse.oom.team14.seat.model.MeetingRoomSeatFactory;
import cse.oom.team14.seat.model.FocusRoomSeatFactory;
import cse.oom.team14.seat.model.OpenSeat;
import cse.oom.team14.seat.model.OpenSeatFactory;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatFactory;
import cse.oom.team14.seat.model.StudyRoomSeat;
import cse.oom.team14.seat.model.StudyRoomSeatFactory;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStates;
import cse.oom.team14.seat.state.SeatStatus;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PatternContractTest {
    @Test
    void statePatternMapsEveryStatusToAState() {
        assertEquals(SeatStatus.values().length, SeatStates.all().size());
        assertTrue(SeatState.class.isInterface());
        assertTrue(OrderState.class.isInterface());
    }

    @Test
    void commandPatternExposesInvokerAndCommandContracts() {
        assertTrue(Command.class.isInterface());
        assertTrue(CommandBus.class.isAssignableFrom(CommandManager.class));
        assertTrue(CommandExecutor.class.isAssignableFrom(CommandManager.class));
    }

    @Test
    void observerPatternSeparatesPublisherAndRegistry() {
        assertTrue(NotificationPublisher.class.isAssignableFrom(NotificationSubject.class));
        assertTrue(NotificationRegistry.class.isAssignableFrom(NotificationSubject.class));
        assertTrue(NotificationPublisher.class.isInterface());
        assertTrue(NotificationRegistry.class.isInterface());
    }

    @Test
    void strategyPatternUsesAContextAndClosedTicketHierarchy() {
        assertTrue(PricingStrategy.class.isInterface());
        assertTrue(PriceQuoter.class.isAssignableFrom(PricingService.class));
        assertTrue(TicketSelection.class.isSealed());
    }

    @Test
    void decoratorPatternSharesTheStrategyContractAndADiscountPolicy() {
        assertTrue(PricingStrategy.class.isAssignableFrom(TimeDiscountDecorator.class));
        assertTrue(DiscountPolicy.class.isInterface());
    }

    @Test
    void factoryPatternHasCreatorAndConcreteProducts() throws Exception {
        assertTrue(Modifier.isAbstract(Seat.class.getModifiers()));
        assertTrue(Modifier.isAbstract(SeatFactory.class.getModifiers()));
        assertTrue(Modifier.isFinal(SeatFactory.class.getDeclaredMethod(
                "createSeats", int.class, int.class, int.class, int.class).getModifiers()));
        assertFalse(Modifier.isPublic(Seat.class.getDeclaredConstructor(int.class, int.class, int.class)
                .getModifiers()));
        assertInstanceOf(OpenSeat.class, OpenSeatFactory.INSTANCE.createSeat(1, 1, 1));
        assertInstanceOf(FocusRoomSeat.class, FocusRoomSeatFactory.INSTANCE.createSeat(1, 1, 1));
        assertInstanceOf(StudyRoomSeat.class, StudyRoomSeatFactory.INSTANCE.createSeat(1, 1, 1));
        assertInstanceOf(MeetingRoomSeat.class, MeetingRoomSeatFactory.INSTANCE.createSeat(1, 1, 1));
    }

    @Test
    void singletonPatternHasAPrivateConstructorAndOneConfiguration() {
        assertTrue(Modifier.isPrivate(CafeConfig.class.getDeclaredConstructors()[0].getModifiers()));
        assertSame(CafeConfig.getInstance(), CafeConfig.getInstance());
        assertSame(CafeConfig.getInstance().dataDir(), CafeConfig.getInstance().dataDir());
    }
}
