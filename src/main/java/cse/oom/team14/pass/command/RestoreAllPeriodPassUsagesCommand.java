package cse.oom.team14.pass.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.pass.PassUsage;
import cse.oom.team14.pass.PeriodPassBook;
import java.util.List;

/** 전체 정액권 사용 이력을 복원한다. */
public final class RestoreAllPeriodPassUsagesCommand extends AbstractCommand {
    private final PeriodPassBook passes;
    private List<PassUsage> restored = List.of();

    public RestoreAllPeriodPassUsagesCommand(PeriodPassBook passes) {
        if (passes == null) throw new IllegalArgumentException("정액권 저장소가 필요합니다.");
        this.passes = passes;
    }

    @Override protected void doExecute() { restored = passes.restoreAll(); }

    @Override protected void doUndo() { passes.reapplyAll(restored); }

    @Override public String getDescription() { return "정액권 사용 전체 복원"; }
}
