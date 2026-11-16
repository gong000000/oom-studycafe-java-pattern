package cse.oom.team14.common.command;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommitHookTest {
    @Test
    void failedSaveRunsRollbackAndReportsTheOriginalFailure() {
        CommitGuard guard = new CommitGuard(() -> action -> {
            throw new IllegalStateException("disk full");
        });
        boolean[] rolledBack = {false};

        assertThrows(IllegalStateException.class,
                () -> guard.save(guard.begin(), CommandAction.EXECUTE, () -> rolledBack[0] = true));

        assertTrue(rolledBack[0]);
    }

    @Test
    void failedRollbackRequiresRestartBeforeTheNextCommit() {
        CommitGuard guard = new CommitGuard(() -> action -> {
            throw new IllegalStateException("disk full");
        });

        assertThrows(IllegalStateException.class,
                () -> guard.save(guard.begin(), CommandAction.EXECUTE, () -> {
                    throw new IllegalStateException("rollback failed");
                }));
        assertThrows(IllegalStateException.class, guard::begin);
    }
}
