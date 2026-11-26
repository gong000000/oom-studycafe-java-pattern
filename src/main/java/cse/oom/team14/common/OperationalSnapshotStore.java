package cse.oom.team14.common;

import java.io.IOException;
import java.util.Optional;

/** 운영 스냅샷 저장·복원 계약을 정의한다. */
public interface OperationalSnapshotStore {
    Optional<OperationalSnapshot> loadOperationalSnapshot() throws IOException, ClassNotFoundException;
    void saveOperationalSnapshot(OperationalSnapshot snapshot, long expectedRevision) throws IOException;
}
