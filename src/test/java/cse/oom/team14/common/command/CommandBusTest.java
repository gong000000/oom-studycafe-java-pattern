package cse.oom.team14.common.command;

import cse.oom.team14.seat.model.OpenSeatFactory;
import cse.oom.team14.seat.model.Seat;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandBusTest {
    @Test
    void managerIsUsableThroughTheBusContract() {
        CommandBus bus = new CommandManager();
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);

        assertFalse(bus.canUndo());
        assertFalse(bus.canRedo());

        bus.execute(new Command() {
            @Override public void execute() { seat.reserve(); }
            @Override public void undo() { seat.cancel(); }
            @Override public String getDescription() { return "test"; }
        });

        assertTrue(bus.canUndo());
        bus.undo();
        assertTrue(seat.isEmpty());
        bus.redo();
        assertFalse(seat.isEmpty());
    }
}
