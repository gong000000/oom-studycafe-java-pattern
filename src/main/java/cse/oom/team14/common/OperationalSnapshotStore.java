package cse.oom.team14.common;

import java.io.IOException;
import java.util.Optional;

public interface OperationalSnapshotStore {
    Optional<OperationalSnapshot> loadOperationalSnapshot() throws IOException, ClassNotFoundException;
    void saveOperationalSnapshot(OperationalSnapshot snapshot, long expectedRevision) throws IOException;
}
