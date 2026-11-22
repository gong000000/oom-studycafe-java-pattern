package cse.oom.team14.payment;

import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.payment.command.PayCommand;
import cse.oom.team14.payment.command.PointChargeRefundCommand;
import cse.oom.team14.payment.command.RefundCommand;
import cse.oom.team14.reservation.model.ReservationBook;
import java.time.Clock;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PaymentService {
    private final BillCalculator bills;
    private final PaymentBook payments;
    private final MemberRegistry members;
    private final CommandExecutor commands;
    private final Clock clock;
    private final Map<PaymentMethod, PaymentProcessor> processors;

    public PaymentService(ReservationBook reservations, OrderBook orders, PaymentBook payments,
                          MemberRegistry members, CommandExecutor commands, Clock clock, ZoneId zone) {
        this(reservations, orders, payments, members, commands, clock, zone, List.of(
                new CardPaymentProcessor(), new CashPaymentProcessor(), new PointPaymentProcessor()));
    }

    public PaymentService(ReservationBook reservations, OrderBook orders, PaymentBook payments,
                          MemberRegistry members, CommandExecutor commands, Clock clock, ZoneId zone,
                          List<PaymentProcessor> processors) {
        if (reservations == null) throw new IllegalArgumentException("예약 저장소가 필요합니다.");
        if (orders == null) throw new IllegalArgumentException("주문 저장소가 필요합니다.");
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (members == null) throw new IllegalArgumentException("회원 저장소가 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 실행기가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        if (processors == null || processors.isEmpty() || processors.stream().anyMatch(p -> p == null)) {
            throw new IllegalArgumentException("결제 전략이 하나 이상 필요합니다.");
        }
        this.bills = new BillCalculator(reservations, orders, payments, zone);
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
    }

    public Bill bill(Member member) {
        return bills.calculate(member);
    }

    public Payment pay(Member member, PaymentMethod method) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) throw new IllegalStateException("관리자 계정으로 결제할 수 없습니다.");
        if (method == null) throw new IllegalArgumentException("결제 수단이 필요합니다.");
        Bill bill = bill(member);
        if (bill.isEmpty()) throw new IllegalStateException("결제할 항목이 없습니다.");
        PayCommand command = preparePayment(member, method, bill);
        commands.execute(command);
        return command.payment();
    }

    public PayCommand preparePayment(Member member, PaymentMethod method, Bill bill) {
        return preparePayment(member, method, bill, PaymentKind.SERVICE);
    }

    public PayCommand preparePayment(Member member, PaymentMethod method, Bill bill, PaymentKind kind) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) throw new IllegalStateException("관리자 계정으로 결제할 수 없습니다.");
        if (method == null) throw new IllegalArgumentException("결제 수단이 필요합니다.");
        if (bill == null) throw new IllegalArgumentException("청구서가 필요합니다.");
        if (kind == null) throw new IllegalArgumentException("결제 종류가 필요합니다.");
        if (bill.isEmpty()) throw new IllegalStateException("결제할 항목이 없습니다.");
        PaymentProcessor processor = processors.get(method);
        if (processor == null) throw new IllegalArgumentException("지원하지 않는 결제 수단입니다: " + method);
        Payment payment = new Payment(UUID.randomUUID().toString(), member.getMemberId(), bill.totalWon(),
                method, clock.instant(), bill.summary(), bill.reservationIds(), bill.orderIds(), kind);
        return new PayCommand(payments, processor, member, bill, payment);
    }

    public Refund refund(Member admin, Payment payment, long amountWon, String reason) {
        if (admin == null || !admin.isAdmin()) throw new IllegalStateException("관리자만 환불할 수 있습니다.");
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        Member payer = members.find(payment.memberId())
                .orElseThrow(() -> new IllegalStateException("결제 회원을 찾을 수 없습니다: " + payment.memberId()));
        if (payment.kind() == PaymentKind.POINT_CHARGE) {
            PointChargeRefundCommand command = new PointChargeRefundCommand(payments, payer, payment,
                    amountWon, reason, clock.instant());
            commands.execute(command);
            return command.refund();
        }
        PaymentProcessor processor = processors.get(payment.method());
        if (processor == null) throw new IllegalArgumentException("지원하지 않는 결제 수단입니다: " + payment.method());
        RefundCommand command = new RefundCommand(payments, processor, payer, payment, amountWon,
                reason, clock.instant());
        commands.execute(command);
        return command.refund();
    }

    public long refundableWon(Payment payment) {
        return payments.remainingWon(payment);
    }

    public List<Payment> paymentsFor(Member member) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) return payments.payments();
        return payments.forMember(member.getMemberId());
    }

    public PaymentBook book() {
        return payments;
    }
}
