package cse.oom.team14.common;

import java.io.IOException;
import java.util.List;

public interface CommandLogStore {
    void appendCommandLog(String line) throws IOException;
    List<String> readCommandLog() throws IOException;
}
