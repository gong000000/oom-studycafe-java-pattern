package cse.oom.team14.payment.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.payment.PaymentProcessor;
import cse.oom.team14.payment.Refund;
import java.time.Instant;
import java.util.UUID;

public final class RefundCommand extends AbstractCommand {
    private final PaymentBook payments;
    private final PaymentProcessor processor;
    private final Member payer;
    private final Payment payment;
    private final Refund refund;

    public RefundCommand(PaymentBook payments, PaymentProcessor processor, Member payer, Payment payment,
                         long amountWon, String reason, Instant refundedAt) {
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (processor == null) throw new IllegalArgumentException("결제 처리기가 필요합니다.");
        if (payer == null) throw new IllegalArgumentException("결제 회원이 필요합니다.");
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        if (refundedAt == null) throw new IllegalArgumentException("환불 시각이 필요합니다.");
        this.payments = payments;
        this.processor = processor;
        this.payer = payer;
        this.payment = payment;
        this.refund = new Refund(UUID.randomUUID().toString(), payment.id(), amountWon, refundedAt, reason);
    }

    public Refund refund() {
        return refund;
    }

    @Override
    public void validateExecute() {
        long remaining = payments.remainingWon(payment);
        if (refund.amountWon() > remaining) {
            throw new IllegalStateException("환불 가능 금액은 " + remaining + "원입니다.");
        }
        if (processor.method() != payment.method()) {
            throw new IllegalStateException("결제 수단이 일치하지 않습니다.");
        }
    }

    @Override
    protected void doExecute() {
        payments.addRefund(refund);
        try {
            processor.refund(payer, refund.amountWon());
        } catch (RuntimeException failure) {
            payments.removeRefund(refund);
            throw failure;
        }
    }

    @Override
    protected void doUndo() {
        if (processor.method() == cse.oom.team14.payment.PaymentMethod.POINT
                && payer.getPointBalanceWon() < refund.amountWon()) {
            throw new IllegalStateException("환불 취소에 필요한 포인트가 부족합니다.");
        }
        processor.restore(payer, refund.amountWon());
        payments.removeRefund(refund);
    }

    @Override
    public String getDescription() {
        return "환불 " + String.format("%,d", refund.amountWon()) + "원";
    }
}
