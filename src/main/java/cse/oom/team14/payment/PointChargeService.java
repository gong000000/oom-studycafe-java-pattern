package cse.oom.team14.payment;

import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.core.command.MacroCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.payment.command.AddPointsCommand;
import cse.oom.team14.payment.command.PayCommand;
import java.util.List;

/** 포인트 충전 상품 구매를 제공한다. */
public final class PointChargeService {
    private final PaymentService payments;
    private final CommandExecutor commands;

    public PointChargeService(PaymentService payments, CommandExecutor commands) {
        if (payments == null) throw new IllegalArgumentException("결제 서비스가 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 실행기가 필요합니다.");
        this.payments = payments;
        this.commands = commands;
    }

    public Payment purchase(Member member, long amountWon, PaymentMethod method) {
        return purchase(member, amountWon, method, 0);
    }

    public Payment purchase(Member member, long amountWon, PaymentMethod method, long cashReceivedWon) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) throw new IllegalStateException("관리자 계정은 포인트를 충전할 수 없습니다.");
        if (amountWon <= 0) throw new IllegalArgumentException("충전 금액은 1원 이상이어야 합니다.");
        if (method == null || method == PaymentMethod.POINT) {
            throw new IllegalArgumentException("포인트 충전은 카드 또는 현금으로만 가능합니다.");
        }
        Bill bill = new Bill(member.getMemberId(), List.of(new BillLine(BillItemType.POINT_CHARGE,
                "points-" + amountWon, "포인트 충전", amountWon)));
        PayCommand pay = payments.preparePayment(member, method, bill, PaymentKind.POINT_CHARGE, cashReceivedWon);
        commands.execute(new MacroCommand("포인트 충전 " + String.format("%,d", amountWon) + "원",
                List.of(new AddPointsCommand(member, amountWon), pay)));
        return pay.payment();
    }
}
