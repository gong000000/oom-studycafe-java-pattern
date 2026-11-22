package cse.oom.team14.notification;

import java.io.IOException;
import java.util.List;

public interface NotificationStore {
    List<Notification> commit(List<Notification> candidates) throws IOException;

    boolean hasNotification(String id);
}
