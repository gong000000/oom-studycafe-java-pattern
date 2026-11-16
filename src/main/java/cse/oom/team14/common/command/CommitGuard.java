package cse.oom.team14.common.command;

import java.util.Objects;
import java.util.function.Supplier;

final class CommitGuard implements CommitHook {
    private final Supplier<Pending> beginCommit;
    private boolean recoveryNeeded;

    CommitGuard(Supplier<Pending> beginCommit) {
        this.beginCommit = Objects.requireNonNull(beginCommit);
    }

    @Override
    public Pending begin() {
        if (recoveryNeeded) throw new IllegalStateException("앱을 재시작해 저장 상태를 복구하세요.");
        return beginCommit.get();
    }

    @Override
    public PostCommit save(Pending pending, CommandAction action, Runnable rollback) {
        try {
            return pending.save(action);
        } catch (RuntimeException failure) {
            try {
                rollback.run();
            } catch (RuntimeException rollbackFailure) {
                recoveryNeeded = true;
                failure.addSuppressed(rollbackFailure);
                throw new IllegalStateException("변경 복구에 실패했습니다. 앱을 재시작하세요.", failure);
            }
            throw failure;
        }
    }
}
