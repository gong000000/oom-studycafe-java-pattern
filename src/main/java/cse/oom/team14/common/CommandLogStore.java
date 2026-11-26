package cse.oom.team14.common;

import java.io.IOException;
import java.util.List;

/** Command 로그 저장소 계약을 정의한다. */
public interface CommandLogStore {
    void appendCommandLog(String line) throws IOException;
    List<String> readCommandLog() throws IOException;
}
