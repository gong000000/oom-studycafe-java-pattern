package cse.oom.team14.notification;

public interface NotificationRegistry {
    Subscription subscribe(Recipient recipient, NotificationObserver observer);

    default Subscription subscribeMember(String memberId, NotificationObserver observer) {
        return subscribe(new Recipient.Member(memberId), observer);
    }

    default Subscription subscribeAdmin(NotificationObserver observer) {
        return subscribe(Recipient.Admin.INSTANCE, observer);
    }
}
