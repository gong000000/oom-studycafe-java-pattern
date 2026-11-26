package cse.oom.team14.payment.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.member.model.Member;

/** 회원 포인트 충전과 Undo 차감을 처리한다. */
public final class AddPointsCommand extends AbstractCommand {
    private final Member member;
    private final long amountWon;

    public AddPointsCommand(Member member, long amountWon) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (amountWon <= 0) throw new IllegalArgumentException("충전 금액은 1원 이상이어야 합니다.");
        this.member = member;
        this.amountWon = amountWon;
    }

    @Override protected void doExecute() { member.addPointsWon(amountWon); }

    @Override protected void doUndo() { member.deductPointsWon(amountWon); }

    @Override public String getDescription() { return "포인트 충전 " + String.format("%,d", amountWon) + "원"; }
}
