package cse.oom.team14.payment.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.payment.Bill;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentRequest;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.PaymentProcessor;
import java.time.Instant;
import java.util.UUID;

/** 결제 처리·결제 기록·Undo를 하나의 Command로 묶는다. */
public final class PayCommand extends AbstractCommand {
    private final PaymentBook payments;
    private final PaymentProcessor processor;
    private final Member member;
    private final Bill bill;
    private final Payment payment;
    private final long cashReceivedWon;

    public PayCommand(PaymentBook payments, PaymentProcessor processor, Member member,
                      Bill bill, PaymentMethod method, Instant paidAt) {
        this(payments, processor, member, bill, new Payment(UUID.randomUUID().toString(),
                requireMember(member).getMemberId(), requireBill(bill).totalWon(), method, paidAt,
                bill.summary(), bill.reservationIds(), bill.orderIds()));
    }

    public PayCommand(PaymentBook payments, PaymentProcessor processor, Member member,
                      Bill bill, Payment payment) {
        this(payments, processor, member, bill, payment, 0);
    }

    public PayCommand(PaymentBook payments, PaymentProcessor processor, Member member,
                      Bill bill, Payment payment, long cashReceivedWon) {
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (processor == null) throw new IllegalArgumentException("결제 처리기가 필요합니다.");
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (bill == null) throw new IllegalArgumentException("청구서가 필요합니다.");
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        if (bill.isEmpty()) throw new IllegalArgumentException("청구 항목이 없습니다.");
        if (bill.totalWon() <= 0) throw new IllegalArgumentException("결제 금액은 1원 이상이어야 합니다.");
        if (payment.amountWon() != bill.totalWon()) {
            throw new IllegalArgumentException("결제 금액과 청구 금액이 다릅니다.");
        }
        this.payments = payments;
        this.processor = processor;
        this.member = member;
        this.bill = bill;
        this.payment = payment;
        this.cashReceivedWon = cashReceivedWon;
    }

    public Payment payment() {
        return payment;
    }

    @Override
    public void validateExecute() {
        if (!bill.memberId().equals(member.getMemberId())
                || !payment.memberId().equals(member.getMemberId())) {
            throw new IllegalStateException("청구서 회원과 결제 회원이 다릅니다.");
        }
        if (payment.amountWon() != bill.totalWon()) {
            throw new IllegalStateException("청구 금액이 변경되었습니다.");
        }
        if (processor.method() != payment.method()) {
            throw new IllegalStateException("결제 수단이 일치하지 않습니다.");
        }
    }

    @Override
    protected void doExecute() {
        boolean paid = false;
        try {
            processor.pay(member, new PaymentRequest(payment.amountWon(), cashReceivedWon));
            paid = true;
            payments.add(payment);
        } catch (RuntimeException failure) {
            if (paid) processor.refund(member, payment.amountWon());
            throw failure;
        }
    }

    @Override
    protected void doUndo() {
        if (!payments.refundsFor(payment.id()).isEmpty()) {
            throw new IllegalStateException("환불된 결제는 되돌릴 수 없습니다.");
        }
        payments.remove(payment);
        processor.refund(member, payment.amountWon());
    }

    @Override
    public String getDescription() {
        return "결제 " + String.format("%,d", payment.amountWon()) + "원 (" + payment.method().label() + ")";
    }

    private static Member requireMember(Member member) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        return member;
    }

    private static Bill requireBill(Bill bill) {
        if (bill == null) throw new IllegalArgumentException("청구서가 필요합니다.");
        return bill;
    }
}
