package cse.oom.team14.common;

import java.io.IOException;

public interface DataStore extends LegacyDataLoader, CommandLogStore, OperationalSnapshotStore {
    final class StaleRevisionException extends IOException {
        public StaleRevisionException() {
            super("다른 실행에서 데이터가 변경되었습니다. 앱을 다시 시작해 주세요.");
        }
    }
}
