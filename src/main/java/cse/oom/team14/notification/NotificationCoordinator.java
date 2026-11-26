package cse.oom.team14.notification;

import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.core.persistence.CommitPhase;
import cse.oom.team14.core.persistence.StaleRevisionException;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Command 커밋과 주기 실행에서 알림 규칙을 평가·저장·발행한다. */
public final class NotificationCoordinator {
    private final NotificationStore store;
    private final Supplier<NotificationContext> contexts;
    private final NotificationPublisher publisher;
    private final Clock clock;
    private final List<NotificationRule> executeRules;
    private final NotificationRule dueRule;

    public NotificationCoordinator(NotificationStore store, Supplier<NotificationContext> contexts,
                                   NotificationPublisher publisher, Clock clock,
                                   List<NotificationRule> executeRules, NotificationRule dueRule) {
        if (store == null) throw new IllegalArgumentException("알림 저장소가 필요합니다.");
        if (contexts == null) throw new IllegalArgumentException("알림 컨텍스트 제공자가 필요합니다.");
        if (publisher == null) throw new IllegalArgumentException("알림 발행자가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        if (executeRules == null || executeRules.isEmpty() || executeRules.stream().anyMatch(rule -> rule == null)) {
            throw new IllegalArgumentException("실행 규칙이 하나 이상 필요합니다.");
        }
        if (dueRule == null) throw new IllegalArgumentException("마감 규칙이 필요합니다.");
        this.store = store;
        this.contexts = contexts;
        this.publisher = publisher;
        this.clock = clock;
        this.executeRules = List.copyOf(executeRules);
        this.dueRule = dueRule;
    }

/** Command 전후 상태를 비교할 저장 훅을 만든다. */
    public CommitHook.Pending beginCommand() {
        NotificationContext before = contexts.get();
        return action -> {
            NotificationContext after = contexts.get();
            List<NotificationRule> rules = action == CommitPhase.EXECUTE
                    ? executeRules : List.of(dueRule);
            List<Notification> candidates = new ArrayList<>();
            Instant now = clock.instant();
            for (NotificationRule rule : rules) {
                candidates.addAll(rule.evaluate(before, after, now));
            }
            List<Notification> saved = commit(candidates);
            return () -> saved.forEach(publisher::publish);
        };
    }

/** 주기 실행에서 시간 기반 알림을 평가하고 발행한다. */
    public void notifyDue() {
        NotificationContext current = contexts.get();
        List<Notification> due = dueRule.evaluate(
                NotificationContext.empty(store::hasNotification), current, clock.instant());
        if (!due.isEmpty()) commit(due).forEach(publisher::publish);
    }

    private List<Notification> commit(List<Notification> candidates) {
        try {
            return store.commit(candidates);
        } catch (IOException ex) {
            String message = ex instanceof StaleRevisionException
                    ? ex.getMessage()
                    : "저장에 실패하여 변경 사항을 취소했습니다.";
            throw new CommitHook.SaveFailure(message, ex);
        }
    }
}
