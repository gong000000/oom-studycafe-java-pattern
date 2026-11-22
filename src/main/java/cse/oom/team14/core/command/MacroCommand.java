package cse.oom.team14.core.command;

import java.util.List;

public final class MacroCommand extends AbstractCommand {
    private final String description;
    private final List<Command> parts;

    public MacroCommand(String description, List<Command> parts) {
        if (description == null || description.isBlank()) throw new IllegalArgumentException("description must not be blank");
        if (parts == null || parts.isEmpty()) throw new IllegalArgumentException("parts must not be empty");
        this.description = description;
        this.parts = List.copyOf(parts);
    }

    @Override
    protected void doExecute() {
        int done = 0;
        try {
            for (Command part : parts) {
                Recovery.execute(part);
                done++;
            }
        } catch (RuntimeException e) {
            for (int i = done - 1; i >= 0; i--) {
                try {
                    Recovery.undo(parts.get(i));
                } catch (RuntimeException rollbackFailure) {
                    e.addSuppressed(rollbackFailure);
                }
            }
            throw e;
        }
    }

    @Override
    protected void doUndo() {
        int undone = 0;
        try {
            for (int i = parts.size() - 1; i >= 0; i--) {
                Recovery.undo(parts.get(i));
                undone++;
            }
        } catch (RuntimeException e) {
            for (int i = parts.size() - undone; i < parts.size(); i++) {
                try {
                    Recovery.execute(parts.get(i));
                } catch (RuntimeException restoreFailure) {
                    e.addSuppressed(restoreFailure);
                }
            }
            throw e;
        }
    }

    @Override
    public void validateExecute() {
        for (Command part : parts) {
            part.validateExecute();
        }
    }

    @Override
    public void validateUndo() {
        for (int i = parts.size() - 1; i >= 0; i--) {
            parts.get(i).validateUndo();
        }
    }

    @Override
    public String getDescription() {
        return description;
    }
}
