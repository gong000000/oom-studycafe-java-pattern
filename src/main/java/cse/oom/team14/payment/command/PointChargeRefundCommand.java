package cse.oom.team14.payment.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.payment.Refund;
import java.time.Instant;
import java.util.UUID;

public final class PointChargeRefundCommand extends AbstractCommand {
    private final PaymentBook payments;
    private final Member payer;
    private final Payment payment;
    private final Refund refund;

    public PointChargeRefundCommand(PaymentBook payments, Member payer, Payment payment,
                                    long amountWon, String reason, Instant refundedAt) {
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (payer == null) throw new IllegalArgumentException("결제 회원이 필요합니다.");
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        this.payments = payments;
        this.payer = payer;
        this.payment = payment;
        this.refund = new Refund(UUID.randomUUID().toString(), payment.id(), amountWon, refundedAt, reason);
    }

    public Refund refund() {
        return refund;
    }

    @Override
    public void validateExecute() {
        if (payer.getPointBalanceWon() < refund.amountWon()) {
            throw new IllegalStateException("충전 취소에 필요한 포인트가 부족합니다.");
        }
        if (refund.amountWon() > payments.remainingWon(payment)) {
            throw new IllegalStateException("환불 가능 금액을 초과했습니다.");
        }
    }

    @Override
    protected void doExecute() {
        payments.addRefund(refund);
        try {
            payer.deductPointsWon(refund.amountWon());
        } catch (RuntimeException failure) {
            payments.removeRefund(refund);
            throw failure;
        }
    }

    @Override
    protected void doUndo() {
        payer.addPointsWon(refund.amountWon());
        payments.removeRefund(refund);
    }

    @Override
    public String getDescription() {
        return "포인트 충전 취소 " + String.format("%,d", refund.amountWon()) + "원";
    }
}
