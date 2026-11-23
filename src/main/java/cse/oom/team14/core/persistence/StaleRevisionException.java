package cse.oom.team14.core.persistence;

import java.io.IOException;

public class StaleRevisionException extends IOException {
    private static final long serialVersionUID = 1L;

    public StaleRevisionException() {
        super("다른 실행에서 데이터가 변경되었습니다. 앱을 다시 시작해 주세요.");
    }
}
