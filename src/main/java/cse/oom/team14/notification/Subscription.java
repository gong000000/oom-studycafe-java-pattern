package cse.oom.team14.notification;

@FunctionalInterface
public interface Subscription extends AutoCloseable {
    @Override
    void close();
}
