package cse.oom.team14.common;

import cse.oom.team14.seat.model.StandardSeatFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CafeSessionTest {
    private interface SessionTest {
        void run(CafeSession session, FileDataStore store) throws Exception;
    }

    private void withTempSession(SessionTest test) throws Exception {
        Path dir = Files.createTempDirectory("studycafe-session");
        try {
            FileDataStore store = new FileDataStore(dir);
            test.run(CafeSession.open(store, new StandardSeatFactory()), store);
        } finally {
            if (Files.exists(dir)) {
                try (var paths = Files.walk(dir)) {
                    paths.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
                }
            }
        }
    }

    @Test
    void anEmptyStoreStartsWithTheDefaultLayout() throws Exception {
        withTempSession((session, store) -> {
            assertEquals(12, session.seats().size());
            assertTrue(session.seats().get(0).isEmpty());
        });
    }

    @Test
    void savedDataIsRestoredOnTheNextOpen() throws Exception {
        withTempSession((session, store) -> {
            session.seats().get(0).reserve();
            session.save();

            CafeSession reopened = CafeSession.open(store, new StandardSeatFactory());

            assertEquals("예약", reopened.seats().get(0).getStateName());
            assertEquals(12, reopened.seats().size());
        });
    }

    @Test
    void theCommandLogIsReadThroughTheSession() throws Exception {
        withTempSession((session, store) -> {
            store.appendCommandLog("EXECUTE | 1F A-1 — 예약");

            assertEquals(1, session.commandLog().size());
        });
    }
}
