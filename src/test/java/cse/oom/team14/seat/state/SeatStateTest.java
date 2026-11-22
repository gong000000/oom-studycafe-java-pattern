package cse.oom.team14.seat.state;


import cse.oom.team14.TestSeatTransitionContext;
import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import cse.oom.team14.seat.model.SeatFactories;

class SeatStateTest {
    @Test
    void testLegalTransition() {
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
        seat.reserve();
        assertTrue(seat.getState() instanceof ReservedState);
        seat.checkIn();
        assertTrue(seat.getState() instanceof OccupiedState);
        seat.checkOut();
        assertTrue(seat.getState() instanceof CleaningState);
        seat.clean("test-key");
        assertTrue(seat.getState() instanceof EmptyState);
    }

    @Test
    void testIllegalTransition() {
        Seat seat = SeatFactories.open().createSeat(2, 1, 1);
        assertThrows(IllegalStateException.class, seat::checkIn);
    }

    @Test
    void testCancelOnlyReserved() {
        Seat seat = SeatFactories.open().createSeat(3, 1, 1);
        assertThrows(IllegalStateException.class, seat::cancel);
        seat.reserve();
        seat.cancel();
        assertSame(EmptyState.INSTANCE, seat.getState());
    }

    @Test
    void testConstructorRejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> SeatFactories.open().createSeat(0, 1, 1));
    }

    @Test
    void awayAndBackTransition() {
        Seat seat = SeatFactories.open().createSeat(4, 1, 1);
        seat.reserve();
        seat.checkIn();
        seat.goOut();
        assertTrue(seat.getState() instanceof AwayState);
        seat.back();
        assertTrue(seat.getState() instanceof OccupiedState);
    }

    @Test
    void cancelledReservationCanBeReserved() {
        Seat seat = SeatFactories.open().createSeat(5, 1, 1);
        seat.reserve();
        seat.cancel();
        seat.reserve();
        assertTrue(seat.getState() instanceof ReservedState);
    }

    @Test
    void awayStateRejectsEverythingExceptBack() {
        Seat seat = SeatFactories.open().createSeat(6, 1, 1);
        seat.reserve(); seat.checkIn(); seat.goOut();
        assertThrows(IllegalStateException.class, seat::reserve);
        assertThrows(IllegalStateException.class, seat::cancel);
        assertThrows(IllegalStateException.class, seat::checkIn);
        assertThrows(IllegalStateException.class, seat::checkOut);
        assertThrows(IllegalStateException.class, seat::goOut);
        assertThrows(IllegalStateException.class, () -> seat.clean("test-key"));
        assertTrue(seat.getState() instanceof AwayState);
    }

    @Test
    void cleaningStateOnlyAllowsClean() {
        Seat seat = SeatFactories.open().createSeat(7, 1, 1);
        seat.reserve(); seat.checkIn(); seat.checkOut();
        assertThrows(IllegalStateException.class, seat::reserve);
        assertThrows(IllegalStateException.class, seat::checkIn);
        assertThrows(IllegalStateException.class, seat::goOut);
        assertThrows(IllegalStateException.class, seat::back);
        assertThrows(IllegalStateException.class, seat::checkOut);
        seat.clean("test-key");
        assertSame(EmptyState.INSTANCE, seat.getState());
    }

    @Test
    void occupiedAndReservedRejectInvalidActions() {
        Seat seat = SeatFactories.open().createSeat(8, 1, 1);
        seat.reserve();
        assertThrows(IllegalStateException.class, seat::reserve);
        assertThrows(IllegalStateException.class, seat::checkOut);
        assertThrows(IllegalStateException.class, seat::goOut);
        seat.checkIn();
        assertThrows(IllegalStateException.class, seat::reserve);
        assertThrows(IllegalStateException.class, seat::cancel);
        assertThrows(IllegalStateException.class, seat::checkIn);
        assertThrows(IllegalStateException.class, seat::back);
        assertThrows(IllegalStateException.class, () -> seat.clean("test-key"));
    }

    @Test
    void everyStateAllowsExactlyItsOwnOperations() {
        record Expected(SeatState state, java.util.Set<SeatOperation> operations) { }
        java.util.List<Expected> cases = java.util.List.of(
                new Expected(EmptyState.INSTANCE, java.util.Set.of(SeatOperation.RESERVE, SeatOperation.RESET)),
                new Expected(ReservedState.INSTANCE, java.util.Set.of(SeatOperation.CANCEL, SeatOperation.CHECK_IN,
                        SeatOperation.RESET)),
                new Expected(OccupiedState.INSTANCE,
                        java.util.Set.of(SeatOperation.CHECK_OUT, SeatOperation.GO_OUT, SeatOperation.RESET)),
                new Expected(AwayState.INSTANCE, java.util.Set.of(SeatOperation.BACK, SeatOperation.RESET)),
                new Expected(CleaningState.INSTANCE, java.util.Set.of(SeatOperation.CLEAN, SeatOperation.RESET)));
        for (Expected expected : cases) {
            for (SeatOperation operation : SeatOperation.values()) {
                assertEquals(expected.operations().contains(operation), expected.state().allows(operation),
                        expected.state().status() + " " + operation);
            }
        }
    }

    @Test
    void onlyOccupiedStateAllowsExtension() {        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
        assertFalse(seat.allowsExtension());
        seat.reserve();
        assertFalse(seat.allowsExtension());
        seat.checkIn();
        assertTrue(seat.allowsExtension());
        seat.goOut();
        assertFalse(seat.allowsExtension());
    }

    @Test
    void seatCapabilitiesMatchTheAllowedTransitions() {
        Seat empty = SeatFactories.open().createSeat(1, 1, 1);
        assertTrue(empty.can(SeatOperation.RESERVE));
        assertFalse(empty.can(SeatOperation.CHECK_IN));

        empty.reserve();
        assertTrue(empty.can(SeatOperation.CANCEL));
        assertTrue(empty.can(SeatOperation.CHECK_IN));
        assertFalse(empty.can(SeatOperation.RESERVE));

        empty.checkIn();
        assertTrue(empty.can(SeatOperation.CHECK_OUT));
        assertTrue(empty.can(SeatOperation.GO_OUT));
        assertTrue(empty.allowsExtension());
        assertFalse(empty.can(SeatOperation.BACK));

        empty.goOut();
        assertTrue(empty.can(SeatOperation.BACK));
        assertFalse(empty.can(SeatOperation.CHECK_OUT));

        empty.back();
        empty.checkOut();
        assertTrue(empty.can(SeatOperation.CLEAN));
        assertFalse(empty.can(SeatOperation.GO_OUT));

        assertThrows(IllegalArgumentException.class, () -> empty.can(null));
    }

    @Test
    void onlyEmptyStateIsVacant() {
        Seat seat = SeatFactories.open().createSeat(9, 1, 1);
        assertSame(EmptyState.INSTANCE, seat.getState());
        seat.reserve();   assertNotSame(EmptyState.INSTANCE, seat.getState());
        seat.checkIn();   assertNotSame(EmptyState.INSTANCE, seat.getState());
        seat.goOut();     assertNotSame(EmptyState.INSTANCE, seat.getState());
        seat.back();
        seat.checkOut();  assertNotSame(EmptyState.INSTANCE, seat.getState());
        seat.clean("test-key");     assertSame(EmptyState.INSTANCE, seat.getState());
    }

    @Test
    void restoreRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> SeatFactories.open().createSeat(1, 1, 1).restore(null));
    }

    @Test
    void seatStatesAreSharedInstances() {
        Seat a = SeatFactories.open().createSeat(1, 1, 1);
        Seat b = SeatFactories.open().createSeat(2, 1, 1);
        assertSame(EmptyState.INSTANCE, a.getState());
        assertSame(a.getState(), b.getState());
        a.reserve();
        b.reserve();
        assertSame(ReservedState.INSTANCE, a.getState());
        assertSame(a.getState(), b.getState());
        a.checkIn();
        assertSame(OccupiedState.INSTANCE, a.getState());
        a.goOut();
        assertSame(AwayState.INSTANCE, a.getState());
        a.back();
        a.checkOut();
        assertSame(CleaningState.INSTANCE, a.getState());
        a.clean("test-key");
        assertSame(EmptyState.INSTANCE, a.getState());
    }

    @Test
    void illegalTransitionMessageNamesTheCurrentState() {
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
        IllegalStateException e = assertThrows(IllegalStateException.class, seat::checkIn);
        assertTrue(e.getMessage().contains("빈좌석"));
        assertTrue(e.getMessage().contains("입실"));
    }

    @Test
    void everyStateAllowsExactlyItsOwnTransitions() {

        int[] allowed = {1, 2, 2, 1, 1};
        SeatState[] states = {EmptyState.INSTANCE, ReservedState.INSTANCE, OccupiedState.INSTANCE,
                AwayState.INSTANCE, CleaningState.INSTANCE};
        for (int i = 0; i < states.length; i++) {
            int ok = 0;
            ok += tryAction(states[i], 0) ? 1 : 0;
            ok += tryAction(states[i], 1) ? 1 : 0;
            ok += tryAction(states[i], 2) ? 1 : 0;
            ok += tryAction(states[i], 3) ? 1 : 0;
            ok += tryAction(states[i], 4) ? 1 : 0;
            ok += tryAction(states[i], 5) ? 1 : 0;
            ok += tryAction(states[i], 6) ? 1 : 0;
            assertEquals(allowed[i], ok);
        }
    }

    private static final SeatTransitionContext CONTEXT = TestSeatTransitionContext.INSTANCE;

    @Test
    void resetIsAllowedFromEveryStateAsAManagementTransition() {
        SeatState[] states = {EmptyState.INSTANCE, ReservedState.INSTANCE, OccupiedState.INSTANCE,
                AwayState.INSTANCE, CleaningState.INSTANCE};
        for (SeatState state : states) {
            assertTrue(state.allows(SeatOperation.RESET));
            assertSame(EmptyState.INSTANCE, state.reset(CONTEXT));
        }
    }

    private boolean tryAction(SeatState state, int action) {
        try {
            switch (action) {
                case 0 -> state.reserve(CONTEXT);
                case 1 -> state.cancel(CONTEXT);
                case 2 -> state.checkIn(CONTEXT);
                case 3 -> state.checkOut(CONTEXT);
                case 4 -> state.goOut(CONTEXT);
                case 5 -> state.back(CONTEXT);
                default -> state.clean(CONTEXT, "test-key");
            }
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
