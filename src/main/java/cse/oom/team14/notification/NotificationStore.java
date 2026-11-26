package cse.oom.team14.notification;

import java.io.IOException;
import java.util.List;

/** 알림 저장과 중복 확인 계약이다. */
public interface NotificationStore {
    List<Notification> commit(List<Notification> candidates) throws IOException;

    boolean hasNotification(String id);
}
