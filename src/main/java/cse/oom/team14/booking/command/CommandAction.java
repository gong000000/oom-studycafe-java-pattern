package cse.oom.team14.booking.command;

public enum CommandAction {
    EXECUTE("실행"),
    UNDO("되돌리기"),
    REDO("다시 실행");

    private final String label;

    CommandAction(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
