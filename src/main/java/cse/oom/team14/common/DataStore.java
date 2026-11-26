package cse.oom.team14.common;

/** 운영 스냅샷·레거시 데이터·Command 로그 저장소 계약을 묶는다. */
public interface DataStore extends LegacyDataLoader, CommandLogStore, OperationalSnapshotStore {
    final class StaleRevisionException extends cse.oom.team14.core.persistence.StaleRevisionException {
        private static final long serialVersionUID = 1L;
    }
}
