package cse.oom.team14.pass.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.pass.PassUsage;
import cse.oom.team14.pass.PeriodPassBook;

/** 예약 취소 시 정액권 사용 이력을 복원한다. */
public final class RestorePeriodPassCommand extends AbstractCommand {
    private final PeriodPassBook passes;
    private final String reservationId;
    private PassUsage restored;

    public RestorePeriodPassCommand(PeriodPassBook passes, String reservationId) {
        if (passes == null) throw new IllegalArgumentException("정액권 저장소가 필요합니다.");
        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException("예약 ID가 필요합니다.");
        }
        this.passes = passes;
        this.reservationId = reservationId;
    }

    @Override
    protected void doExecute() {
        restored = passes.restore(reservationId)
                .orElseThrow(() -> new IllegalStateException("복원할 정액권 사용 이력이 없습니다."));
    }

    @Override protected void doUndo() { passes.reapply(restored); }

    @Override public String getDescription() { return "정액권 사용 복원"; }
}
