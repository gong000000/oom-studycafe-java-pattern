package cse.oom.team14.common.singleton;

import cse.oom.team14.common.FileDataStore;
import java.nio.file.Path;

public final class DataManager extends FileDataStore {
    private DataManager() {
        super(Path.of("data"));
    }

    private static class Holder {
        static final DataManager INSTANCE = new DataManager();
    }

    public static DataManager getInstance() {
        return Holder.INSTANCE;
    }
}
