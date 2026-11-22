package cse.oom.team14.core.persistence;

public interface CommitHook {
    CommitHook NONE = new CommitHook() {
        @Override public Pending begin() { return phase -> PostCommit.NOOP; }
        @Override public PostCommit save(Pending pending, CommitPhase phase, Runnable rollback) {
            return pending.save(phase);
        }
    };

    Pending begin();

    PostCommit save(Pending pending, CommitPhase phase, Runnable rollback);

    @FunctionalInterface
    interface Pending {
        PostCommit save(CommitPhase phase);
    }

    @FunctionalInterface
    interface PostCommit extends Runnable {
        PostCommit NOOP = () -> { };
    }

    final class SaveFailure extends IllegalStateException {
        public SaveFailure(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
