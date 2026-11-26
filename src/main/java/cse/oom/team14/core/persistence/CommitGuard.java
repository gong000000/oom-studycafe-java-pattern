package cse.oom.team14.core.persistence;

import java.util.Objects;
import java.util.function.Supplier;

/** 저장 실패 시 롤백하고 복구 필요 상태를 관리한다. */
public final class CommitGuard implements CommitHook {
    private final Supplier<Pending> beginCommit;
    private boolean recoveryNeeded;

    public CommitGuard(Supplier<Pending> beginCommit) {
        this.beginCommit = Objects.requireNonNull(beginCommit);
    }

    @Override
    public Pending begin() {
        if (recoveryNeeded) throw new IllegalStateException("앱을 재시작해 저장 상태를 복구하세요.");
        return beginCommit.get();
    }

    @Override
    public PostCommit save(Pending pending, CommitPhase phase, Runnable rollback) {
        try {
            return pending.save(phase);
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
