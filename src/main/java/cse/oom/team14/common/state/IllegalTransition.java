package cse.oom.team14.common.state;

public final class IllegalTransition {
    private IllegalTransition() { }

    public static IllegalStateException of(String stateName, String action) {
        return new IllegalStateException("'" + stateName + "' 상태에서는 " + action + "할 수 없습니다.");
    }
}
