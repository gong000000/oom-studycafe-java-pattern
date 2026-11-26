package cse.oom.team14.pass;

import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.core.command.MacroCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.pass.command.AddPeriodPassCommand;
import cse.oom.team14.payment.Bill;
import cse.oom.team14.payment.BillItemType;
import cse.oom.team14.payment.BillLine;
import cse.oom.team14.payment.PaymentKind;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.payment.command.PayCommand;
import cse.oom.team14.pricing.PriceList;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/** 정액권 구매·조회를 제공한다. */
public final class PeriodPassService {
    private final PeriodPassBook passes;
    private final PaymentService payments;
    private final PriceList prices;
    private final CommandExecutor commands;
    private final Clock clock;

    public PeriodPassService(PeriodPassBook passes, PaymentService payments, PriceList prices,
                             CommandExecutor commands, Clock clock) {
        if (passes == null) throw new IllegalArgumentException("정액권 저장소가 필요합니다.");
        if (payments == null) throw new IllegalArgumentException("결제 서비스가 필요합니다.");
        if (prices == null) throw new IllegalArgumentException("가격표가 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 실행기가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        this.passes = passes;
        this.payments = payments;
        this.prices = prices;
        this.commands = commands;
        this.clock = clock;
    }

    public PeriodPass purchase(Member member, int weeks, PaymentMethod method) {
        return purchase(member, weeks, method, 0);
    }

    public PeriodPass purchase(Member member, int weeks, PaymentMethod method, long cashReceivedWon) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) throw new IllegalStateException("관리자 계정은 정액권을 구매할 수 없습니다.");
        if (!prices.periodPassWeeks().contains(weeks)) {
            throw new IllegalArgumentException("판매하지 않는 정액권 기간입니다: " + weeks);
        }
        long price = prices.periodPassPrice(weeks);
        Bill bill = new Bill(member.getMemberId(), List.of(new BillLine(BillItemType.PASS,
                "period-pass-" + weeks + "w", weeks + "주 정액권", price)));
        PayCommand pay = payments.preparePayment(member, method, bill, PaymentKind.PASS, cashReceivedWon);
        var now = clock.instant();
        int uses = Math.multiplyExact(weeks, 7);
        PeriodPass pass = new PeriodPass(UUID.randomUUID().toString(), member.getMemberId(), weeks,
                now, now, now.plus(weeks * 7L, ChronoUnit.DAYS), price, pay.payment().id(),
                uses, uses);
        commands.execute(new MacroCommand(weeks + "주 정액권 구매",
                List.of(new AddPeriodPassCommand(passes, pass), pay)));
        return pass;
    }

    public List<PeriodPass> activePasses(Member member) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        return passes.activePasses(member.getMemberId(), clock.instant());
    }

    public PeriodPassBook book() {
        return passes;
    }
}
