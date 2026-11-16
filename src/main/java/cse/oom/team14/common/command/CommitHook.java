package cse.oom.team14.common.command;

public interface CommitHook {
    CommitHook NONE = new CommitHook() {
        @Override public Pending begin() { return action -> PostCommit.NOOP; }
        @Override public PostCommit save(Pending pending, CommandAction action, Runnable rollback) {
            return pending.save(action);
        }
    };

    Pending begin();

    PostCommit save(Pending pending, CommandAction action, Runnable rollback);

    @FunctionalInterface
    interface Pending {
        PostCommit save(CommandAction action);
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
