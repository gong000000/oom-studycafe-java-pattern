package cse.oom.team14.notification;

import java.time.Instant;
import java.util.List;

public interface NotificationRule {
    List<Notification> evaluate(NotificationContext before, NotificationContext after, Instant now);
}
