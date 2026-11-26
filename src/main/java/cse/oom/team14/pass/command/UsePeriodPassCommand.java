package cse.oom.team14.pass.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.pass.PeriodPassBook;
import java.time.Instant;

/** 예약 시 정액권 사용 횟수를 차감한다. */
public final class UsePeriodPassCommand extends AbstractCommand {
    private final PeriodPassBook passes;
    private final String passId;
    private final String reservationId;
    private final Instant usedAt;

    public UsePeriodPassCommand(PeriodPassBook passes, String passId, String reservationId, Instant usedAt) {
        if (passes == null) throw new IllegalArgumentException("정액권 저장소가 필요합니다.");
        if (passId == null || passId.isBlank()) throw new IllegalArgumentException("정액권 ID가 필요합니다.");
        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException("예약 ID가 필요합니다.");
        }
        if (usedAt == null) throw new IllegalArgumentException("사용 시각이 필요합니다.");
        this.passes = passes;
        this.passId = passId;
        this.reservationId = reservationId;
        this.usedAt = usedAt;
    }

    @Override protected void doExecute() { passes.use(passId, reservationId, usedAt); }

    @Override protected void doUndo() {
        if (passes.restore(reservationId).isEmpty()) {
            throw new IllegalStateException("정액권 사용 이력을 되돌릴 수 없습니다.");
        }
    }

    @Override public String getDescription() { return "정액권 사용 차감"; }
}
