package cse.oom.team14.notification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReservationSubjectTest {
    @Test
    void filtersRecipientsAndIsolatesFailuresAndClosedSubscriptions() {
        ReservationSubject subject = new ReservationSubject();
        List<Notification> memberA = new ArrayList<>();
        List<Notification> memberB = new ArrayList<>();
        List<Notification> admin = new ArrayList<>();
        UserObserver listener = memberA::add;
        subject.subscribeMember("A", event -> { throw new IllegalStateException("observer failed"); });
        Runnable unregister = subject.subscribeMember("A", listener);
        subject.subscribeMember("A", listener);
        subject.subscribeMember("B", memberB::add);
        subject.subscribeAdmin(admin::add);

        Notification reservation = new Notification("one", NotificationType.RESERVATION_CONFIRMED,
                "A", Instant.EPOCH, "예약 완료");
        Notification stock = new Notification("two", NotificationType.LOW_STOCK,
                null, Instant.EPOCH, "재고 부족");
        subject.publish(reservation);
        subject.publish(stock);
        unregister.run();
        subject.publish(reservation);

        assertEquals(List.of(reservation), memberA);
        assertTrue(memberB.isEmpty());
        assertEquals(List.of(stock), admin);
    }
}
