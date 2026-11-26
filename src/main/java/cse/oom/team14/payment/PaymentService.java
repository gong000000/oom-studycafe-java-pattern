package cse.oom.team14.payment;

import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.payment.command.PayCommand;
import cse.oom.team14.payment.command.PointChargeRefundCommand;
import cse.oom.team14.payment.command.RefundCommand;
import java.time.Clock;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 청구서 계산·결제·환불을 결제 전략과 Command에 위임한다. */
public final class PaymentService {
    private final BillQuoter bills;
    private final PaymentBook payments;
    private final MemberRegistry members;
    private final CommandExecutor commands;
    private final Clock clock;
    private final Map<PaymentMethod, PaymentProcessor> processors;
    private final Map<PaymentKind, RefundHandler> refundHandlers;

    public PaymentService(BillQuoter bills, PaymentBook payments, MemberRegistry members,
                          CommandExecutor commands, Clock clock, List<PaymentProcessor> processors) {
        if (bills == null) throw new IllegalArgumentException("청구서 계산기가 필요합니다.");
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (members == null) throw new IllegalArgumentException("회원 저장소가 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 실행기가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        if (processors == null || processors.isEmpty() || processors.stream().anyMatch(p -> p == null)) {
            throw new IllegalArgumentException("결제 전략이 하나 이상 필요합니다.");
        }
        this.bills = bills;
        this.payments = payments;
        this.members = members;
        this.commands = commands;
        this.clock = clock;
        this.processors = new EnumMap<>(PaymentMethod.class);
        for (PaymentProcessor processor : processors) {
            if (this.processors.putIfAbsent(processor.method(), processor) != null) {
                throw new IllegalArgumentException("중복된 결제 수단입니다: " + processor.method());
            }
        }
        this.refundHandlers = new EnumMap<>(PaymentKind.class);
        this.refundHandlers.put(PaymentKind.POINT_CHARGE, this::refundPointCharge);
        this.refundHandlers.put(PaymentKind.SERVICE, this::refundService);
        this.refundHandlers.put(PaymentKind.PASS, this::refundService);
    }

    public Bill bill(Member member) {
        return bills.calculate(member);
    }

    public Payment pay(Member member, PaymentMethod method) {
        return pay(member, method, 0);
    }

    public Payment pay(Member member, PaymentMethod method, long cashReceivedWon) {
        return payWithReceipt(member, method, cashReceivedWon).payment();
    }

/** 청구서와 결제 결과를 묶은 영수증을 반환한다. */
    public PaymentReceipt payWithReceipt(Member member, PaymentMethod method, long cashReceivedWon) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) throw new IllegalStateException("관리자 계정으로 결제할 수 없습니다.");
        if (method == null) throw new IllegalArgumentException("결제 수단이 필요합니다.");
        Bill bill = bill(member);
        if (bill.isEmpty()) throw new IllegalStateException("결제할 항목이 없습니다.");
        PayCommand command = preparePayment(member, method, bill, PaymentKind.SERVICE, cashReceivedWon);
        commands.execute(command);
        return new PaymentReceipt(command.payment(), bill);
    }

/** 회원·청구서·결제수단을 검증해 PayCommand를 준비한다. */
    public PayCommand preparePayment(Member member, PaymentMethod method, Bill bill, PaymentKind kind,
                                     long cashReceivedWon) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) throw new IllegalStateException("관리자 계정으로 결제할 수 없습니다.");
        if (method == null) throw new IllegalArgumentException("결제 수단이 필요합니다.");
        if (bill == null) throw new IllegalArgumentException("청구서가 필요합니다.");
        if (kind == null) throw new IllegalArgumentException("결제 종류가 필요합니다.");
        if (!bill.memberId().equals(member.getMemberId())) {
            throw new IllegalArgumentException("청구서 회원과 결제 회원이 다릅니다.");
        }
        if (bill.isEmpty()) throw new IllegalStateException("결제할 항목이 없습니다.");
        PaymentProcessor processor = processors.get(method);
        if (processor == null) throw new IllegalArgumentException("지원하지 않는 결제 수단입니다: " + method);
        Payment payment = new Payment(UUID.randomUUID().toString(), member.getMemberId(), bill.totalWon(),
                method, clock.instant(), bill.summary(), bill.reservationIds(), bill.orderIds(), kind);
        return new PayCommand(payments, processor, member, bill, payment, cashReceivedWon);
    }

/** 관리자 환불을 결제 종류별 RefundHandler에 위임한다. */
    public Refund refund(Member admin, Payment payment, long amountWon, String reason) {
        if (admin == null || !admin.isAdmin()) throw new IllegalStateException("관리자만 환불할 수 있습니다.");
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        Payment stored = payments.require(payment.id());
        Member payer = members.find(stored.memberId())
                .orElseThrow(() -> new IllegalStateException("결제 회원을 찾을 수 없습니다: " + stored.memberId()));
        RefundHandler handler = refundHandlers.get(stored.kind());
        if (handler == null) {
            throw new IllegalArgumentException("지원하지 않는 결제 종류입니다: " + stored.kind());
        }
        return handler.refund(stored, payer, amountWon, reason);
    }

    private Refund refundPointCharge(Payment payment, Member payer, long amountWon, String reason) {
        PaymentProcessor processor = processors.get(payment.method());
        if (processor == null) throw new IllegalArgumentException("지원하지 않는 결제 수단입니다: " + payment.method());
        PointChargeRefundCommand command = new PointChargeRefundCommand(payments, payer, payment,
                processor, amountWon, reason, clock.instant());
        commands.execute(command);
        return command.refund();
    }

    private Refund refundService(Payment payment, Member payer, long amountWon, String reason) {
        PaymentProcessor processor = processors.get(payment.method());
        if (processor == null) throw new IllegalArgumentException("지원하지 않는 결제 수단입니다: " + payment.method());
        RefundCommand command = new RefundCommand(payments, processor, payer, payment, amountWon,
                reason, clock.instant());
        commands.execute(command);
        return command.refund();
    }

    public long refundableWon(Payment payment) {
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        return payments.remainingWon(payments.require(payment.id()));
    }

    public List<Payment> paymentsFor(Member member) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) return payments.payments();
        return payments.forMember(member.getMemberId());
    }

    public PaymentBook book() {
        return payments;
    }

    @FunctionalInterface
    private interface RefundHandler {
        Refund refund(Payment payment, Member payer, long amountWon, String reason);
    }
}
