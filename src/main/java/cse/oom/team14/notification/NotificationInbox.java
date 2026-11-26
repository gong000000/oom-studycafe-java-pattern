package cse.oom.team14.notification;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 수신자별 알림함과 삭제된 알림 ID를 관리한다. */
public final class NotificationInbox {
    private final List<Notification> notifications;
    private final Set<String> clearedIds;

    public NotificationInbox() {
        this(List.of(), Set.of());
    }

    public NotificationInbox(List<Notification> notifications, Set<String> clearedIds) {
        if (notifications == null || clearedIds == null) {
            throw new IllegalArgumentException("알림함 상태가 필요합니다.");
        }
        this.notifications = List.copyOf(notifications);
        this.clearedIds = Set.copyOf(clearedIds);
    }

    public AddResult addAll(List<Notification> candidates) {
        if (candidates == null) throw new IllegalArgumentException("추가할 알림이 필요합니다.");
        Map<String, Notification> inbox = new LinkedHashMap<>();
        notifications.forEach(notification -> inbox.put(notification.id(), notification));
        List<Notification> added = new ArrayList<>();
        for (Notification candidate : candidates) {
            if (candidate == null) throw new IllegalArgumentException("추가할 알림은 null일 수 없습니다.");
            if (!clearedIds.contains(candidate.id())
                    && inbox.putIfAbsent(candidate.id(), candidate) == null) {
                added.add(candidate);
            }
        }
        return new AddResult(new NotificationInbox(inbox.values().stream().toList(), clearedIds),
                List.copyOf(added));
    }

    public boolean has(String id) {
        return clearedIds.contains(id)
                || notifications.stream().anyMatch(notification -> notification.id().equals(id));
    }

    public List<Notification> forMember(String memberId) {
        Recipient.Member recipient = new Recipient.Member(memberId);
        return notifications.stream().filter(notification -> recipient.equals(notification.recipient())).toList();
    }

    public List<Notification> forAdmin() {
        return notifications.stream().filter(Notification::isForAdmin).toList();
    }

    public List<Notification> notifications() { return notifications; }
    public Set<String> clearedIds() { return clearedIds; }

    public NotificationInbox clearedFor(Recipient recipient) {
        if (recipient == null) throw new IllegalArgumentException("수신자가 필요합니다.");
        List<Notification> nextInbox = new ArrayList<>();
        Set<String> nextCleared = new HashSet<>(clearedIds);
        for (Notification notification : notifications) {
            if (recipient.equals(notification.recipient())) {
                nextCleared.add(notification.id());
            } else {
                nextInbox.add(notification);
            }
        }
        return new NotificationInbox(nextInbox, nextCleared);
    }

    public boolean isEmpty() { return notifications.isEmpty(); }

    public record AddResult(NotificationInbox inbox, List<Notification> added) {
        public AddResult {
            if (inbox == null || added == null) throw new IllegalArgumentException("알림함 결과가 필요합니다.");
        }
    }
}
