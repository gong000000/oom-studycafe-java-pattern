package cse.oom.team14.notification;

@FunctionalInterface

/** Observer 구독 해제 핸들이다. */
public interface Subscription extends AutoCloseable {
    @Override
    void close();
}
