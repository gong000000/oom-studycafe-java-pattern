package cse.oom.team14.common;

import java.io.IOException;
import java.util.Optional;

public interface DataStore extends SeatStore, MemberStore, OrderStore, ReservationStore, CommandLogStore {
    final class StaleRevisionException extends IOException {
        public StaleRevisionException() {
            super("다른 실행에서 데이터가 변경되었습니다. 앱을 다시 시작해 주세요.");
        }
    }

    String location();

    default Optional<OperationalSnapshot> loadOperationalSnapshot() throws IOException, ClassNotFoundException {
        return Optional.empty();
    }

    default void saveOperationalSnapshot(OperationalSnapshot snapshot, long expectedRevision) throws IOException {
        throw new IOException("운영 데이터의 일괄 저장을 지원하지 않습니다.");
    }
}
