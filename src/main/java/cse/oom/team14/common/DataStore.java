package cse.oom.team14.common;

public interface DataStore extends LegacyDataLoader, CommandLogStore, OperationalSnapshotStore {
    final class StaleRevisionException extends cse.oom.team14.core.persistence.StaleRevisionException {
        private static final long serialVersionUID = 1L;
    }
}
