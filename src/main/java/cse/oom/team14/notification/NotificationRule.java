package cse.oom.team14.notification;

import java.time.Instant;
import java.util.List;

/** 상태 변화에서 알림 후보를 계산하는 Strategy 계약이다. */
public interface NotificationRule {
    List<Notification> evaluate(NotificationContext before, NotificationContext after, Instant now);
}
