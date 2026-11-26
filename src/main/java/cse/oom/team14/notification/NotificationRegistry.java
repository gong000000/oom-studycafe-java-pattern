package cse.oom.team14.notification;

/** 수신자별 구독 등록 계약이다. */
public interface NotificationRegistry {
    Subscription subscribe(Recipient recipient, NotificationObserver observer);

    default Subscription subscribeMember(String memberId, NotificationObserver observer) {
        return subscribe(new Recipient.Member(memberId), observer);
    }

    default Subscription subscribeAdmin(NotificationObserver observer) {
        return subscribe(Recipient.Admin.INSTANCE, observer);
    }
}
