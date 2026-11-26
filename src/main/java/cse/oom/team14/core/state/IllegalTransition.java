package cse.oom.team14.core.state;

/** 허용되지 않은 상태 전이 예외를 만든다. */
public final class IllegalTransition {
    private IllegalTransition() { }

    public static IllegalStateException of(String stateName, String action) {
        return new IllegalStateException("'" + stateName + "' 상태에서는 " + action + "할 수 없습니다.");
    }
}
