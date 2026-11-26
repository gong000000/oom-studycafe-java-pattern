package cse.oom.team14.core.command;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CommandManagerConcurrencyTest {
    private static final class NoopCommand extends AbstractCommand {
        @Override protected void doExecute() { }
        @Override protected void doUndo() { }
        @Override public String getDescription() { return "동시 실행 명령"; }
    }

    @Test
    void concurrentCommandsAreRecordedExactlyOnce() throws Exception {
        CommandManager manager = new CommandManager();
        int count = 32;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    manager.execute(new NoopCommand());
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) future.get();
        } finally {
            pool.shutdownNow();
        }

        assertEquals(count, manager.size());
        for (int i = 0; i < count; i++) manager.undo();
        assertFalse(manager.canUndo());
    }
}
