package cse.oom.team14;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.CommandBus;
import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.core.command.CommandGuard;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.notification.NotificationPublisher;
import cse.oom.team14.notification.NotificationRegistry;
import cse.oom.team14.notification.NotificationSubject;
import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.pricing.DiscountPolicy;
import cse.oom.team14.pricing.PriceQuoter;
import cse.oom.team14.pricing.PricingDecorator;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.PricingStrategy;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeDiscountDecorator;
import cse.oom.team14.seat.model.Building;
import cse.oom.team14.seat.model.Floor;
import cse.oom.team14.seat.model.FocusRoomSeat;
import cse.oom.team14.seat.model.FocusRoomSeatFactory;
import cse.oom.team14.seat.model.LoungeSeat;
import cse.oom.team14.seat.model.LoungeSeatFactory;
import cse.oom.team14.seat.model.MeetingRoomSeat;
import cse.oom.team14.seat.model.MeetingRoomSeatFactory;
import cse.oom.team14.seat.model.OpenSeat;
import cse.oom.team14.seat.model.OpenSeatFactory;
import cse.oom.team14.seat.model.PhoneBoothSeat;
import cse.oom.team14.seat.model.PhoneBoothSeatFactory;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatComponent;
import cse.oom.team14.seat.model.SeatFactory;
import cse.oom.team14.seat.model.SeatGroup;
import cse.oom.team14.seat.model.StudyRoomSeat;
import cse.oom.team14.seat.model.StudyRoomSeatFactory;
import cse.oom.team14.seat.model.Zone;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.ReservedState;
import cse.oom.team14.seat.state.SeatOperation;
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
        assertSame(EmptyState.INSTANCE, ReservedState.INSTANCE.reset());
        assertTrue(ReservedState.INSTANCE.allows(SeatOperation.CHECK_IN));
    }

    @Test
    void commandPatternExposesInvokerAndCommandContracts() {
        assertTrue(Command.class.isInterface());
        assertTrue(CommandGuard.class.isInterface());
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
        assertTrue(PricingStrategy.class.isAssignableFrom(PricingDecorator.class));
        assertTrue(Modifier.isAbstract(PricingDecorator.class.getModifiers()));
        assertTrue(PricingDecorator.class.isAssignableFrom(TimeDiscountDecorator.class));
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
        assertInstanceOf(LoungeSeat.class, LoungeSeatFactory.INSTANCE.createSeat(1, 1, 1));
        assertInstanceOf(PhoneBoothSeat.class, PhoneBoothSeatFactory.INSTANCE.createSeat(1, 1, 1));
    }

    @Test
    void compositePatternSharesOneComponentContractBetweenLeafAndGroups() throws Exception {
        assertTrue(SeatComponent.class.isInterface());
        assertTrue(SeatComponent.class.isAssignableFrom(Seat.class));
        assertTrue(SeatComponent.class.isAssignableFrom(SeatGroup.class));
        assertTrue(Modifier.isAbstract(SeatGroup.class.getModifiers()));
        assertFalse(SeatGroup.class.isAssignableFrom(Seat.class));
        assertTrue(SeatGroup.class.isAssignableFrom(Zone.class));
        assertTrue(SeatGroup.class.isAssignableFrom(Floor.class));
        assertTrue(SeatGroup.class.isAssignableFrom(Building.class));
        assertFalse(Modifier.isPublic(SeatGroup.class.getDeclaredConstructors()[0].getModifiers()));
        assertTrue(Modifier.isFinal(SeatGroup.class.getDeclaredMethod("statusCounts").getModifiers()));
        assertTrue(Modifier.isFinal(SeatGroup.class.getDeclaredMethod("getSurchargeWon").getModifiers()));
    }
}
