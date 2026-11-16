package cse.oom.team14.common;

import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.order.StockService;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.seat.model.SeatLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockCommandTest {
    @Test
    void stockAdjustmentIsUndoableThroughTheCommandManager() throws Exception {
        Path dir = Files.createTempDirectory("studycafe-stock-command");
        try {
            CafeSession session = CafeSession.open(new FileDataStore(dir), SeatLayout.standard());
            CommandManager commands = new CommandManager();

            new StockService(session.inventory(), commands).adjust(Drink.LATTE, 7);
            assertEquals(7, session.stock().get(Drink.LATTE));
            assertTrue(commands.canUndo());

            commands.undo();
            assertEquals(0, session.stock().getOrDefault(Drink.LATTE, 0));

            commands.redo();
            assertEquals(7, session.stock().get(Drink.LATTE));
        } finally {
            try (var paths = Files.walk(dir)) {
                paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }
}
