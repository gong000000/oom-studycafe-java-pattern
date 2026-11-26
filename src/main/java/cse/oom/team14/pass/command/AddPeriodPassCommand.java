package cse.oom.team14.pass.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.pass.PeriodPass;
import cse.oom.team14.pass.PeriodPassBook;

/** 정액권 등록과 Undo 제거를 처리한다. */
public final class AddPeriodPassCommand extends AbstractCommand {
    private final PeriodPassBook passes;
    private final PeriodPass pass;

    public AddPeriodPassCommand(PeriodPassBook passes, PeriodPass pass) {
        if (passes == null) throw new IllegalArgumentException("정액권 저장소가 필요합니다.");
        if (pass == null) throw new IllegalArgumentException("정액권이 필요합니다.");
        this.passes = passes;
        this.pass = pass;
    }

    @Override protected void doExecute() { passes.add(pass); }

    @Override protected void doUndo() { passes.remove(pass); }

    @Override public String getDescription() { return pass.displayName() + " 등록"; }
}
