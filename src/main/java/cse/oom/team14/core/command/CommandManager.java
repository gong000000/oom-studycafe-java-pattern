package cse.oom.team14.core.command;

import cse.oom.team14.core.persistence.CommitGuard;
import cse.oom.team14.core.persistence.CommitHook;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/** Command 실행·이력·Undo/Redo를 직렬화하는 Invoker 구현이다. */
public class CommandManager implements CommandBus {
    private final CommandHistory history = new CommandHistory();
    private final CommandNotifier notifier = new CommandNotifier();
    private final CommandTransaction transaction;
    private final ReentrantLock lock = new ReentrantLock();

    public CommandManager() {
        this(CommitHook.NONE);
    }

    public CommandManager(CommitHook commitHook) {
        this.transaction = new CommandTransaction(history, notifier, Objects.requireNonNull(commitHook));
    }

    public static CommandManager withCommit(Supplier<CommitHook.Pending> beginCommit) {
        if (beginCommit == null) throw new IllegalArgumentException("beginCommit must not be null");
        return new CommandManager(new CommitGuard(beginCommit));
    }

    @Override
    public void addListener(CommandListener listener) {
        notifier.add(listener);
    }

    @Override
    public void removeListener(CommandListener listener) {
        notifier.remove(listener);
    }

    @Override
/** 전역 락 안에서 Command 트랜잭션을 실행한다. */
    public void execute(Command command) {
        if (command == null) throw new IllegalArgumentException("command must not be null");
        lock.lock();
        try {
            transaction.execute(command);
        } finally {
            lock.unlock();
        }
    }

    @Override
/** 가장 최근 Command를 Undo하고 Redo 스택으로 이동한다. */
    public Command undo() {
        lock.lock();
        try {
            return transaction.undo();
        } finally {
            lock.unlock();
        }
    }

    @Override
/** Redo 스택의 Command를 다시 실행한다. */
    public Command redo() {
        lock.lock();
        try {
            return transaction.redo();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean canUndo() {
        lock.lock();
        try {
            return history.canUndo();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean canRedo() {
        lock.lock();
        try {
            return history.canRedo();
        } finally {
            lock.unlock();
        }
    }

    public int size() {
        lock.lock();
        try {
            return history.size();
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void clear() {
        lock.lock();
        try {
            history.clear();
        } finally {
            lock.unlock();
        }
    }
}
