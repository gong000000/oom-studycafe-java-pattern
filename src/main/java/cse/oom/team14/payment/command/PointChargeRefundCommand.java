package cse.oom.team14.payment.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.payment.PaymentProcessor;
import cse.oom.team14.payment.Refund;
import java.time.Instant;
import java.util.UUID;

/** 포인트 충전 취소 시 포인트 회수와 원결제 환불을 함께 처리한다. */
public final class PointChargeRefundCommand extends AbstractCommand {
    private final PaymentBook payments;
    private final Member payer;
    private final Payment payment;
    private final PaymentProcessor processor;
    private final Refund refund;

    public PointChargeRefundCommand(PaymentBook payments, Member payer, Payment payment,
                                    PaymentProcessor processor, long amountWon, String reason,
                                    Instant refundedAt) {
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (payer == null) throw new IllegalArgumentException("결제 회원이 필요합니다.");
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        if (processor == null) throw new IllegalArgumentException("결제 처리기가 필요합니다.");
        this.payments = payments;
        this.payer = payer;
        this.payment = payment;
        this.processor = processor;
        this.refund = new Refund(UUID.randomUUID().toString(), payment.id(), amountWon, refundedAt, reason);
    }

    public Refund refund() {
        return refund;
    }

    @Override
    public void validateExecute() {
        if (processor.method() != payment.method()) {
            throw new IllegalStateException("결제 수단이 일치하지 않습니다.");
        }
        if (payer.getPointBalanceWon() < refund.amountWon()) {
            throw new IllegalStateException("충전 취소에 필요한 포인트가 부족합니다.");
        }
        if (refund.amountWon() > payments.remainingWon(payment)) {
            throw new IllegalStateException("환불 가능 금액을 초과했습니다.");
        }
    }

    @Override
/** 포인트를 회수하고 원 결제 수단으로 환불한다. */
    protected void doExecute() {
        payments.addRefund(refund);
        boolean pointsDeducted = false;
        boolean tenderRefunded = false;
        try {
            payer.deductPointsWon(refund.amountWon());
            pointsDeducted = true;
            processor.refund(payer, refund.amountWon());
            tenderRefunded = true;
        } catch (RuntimeException failure) {
            rollback(failure, pointsDeducted, tenderRefunded);
            payments.removeRefund(refund);
            throw failure;
        }
    }

    @Override
/** 포인트와 원 결제 수단을 함께 복원한다. */
    protected void doUndo() {
        boolean pointsRestored = false;
        boolean tenderRestored = false;
        try {
            payer.addPointsWon(refund.amountWon());
            pointsRestored = true;
            processor.restore(payer, refund.amountWon());
            tenderRestored = true;
            payments.removeRefund(refund);
        } catch (RuntimeException failure) {
            rollbackUndo(failure, pointsRestored, tenderRestored);
            throw failure;
        }
    }

    private void rollback(RuntimeException failure, boolean pointsDeducted, boolean tenderRefunded) {
        if (tenderRefunded) {
            try {
                processor.restore(payer, refund.amountWon());
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
        }
        if (pointsDeducted) {
            try {
                payer.addPointsWon(refund.amountWon());
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
        }
    }

    private void rollbackUndo(RuntimeException failure, boolean pointsRestored, boolean tenderRestored) {
        if (tenderRestored) {
            try {
                processor.refund(payer, refund.amountWon());
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
        }
        if (pointsRestored) {
            try {
                payer.deductPointsWon(refund.amountWon());
            } catch (RuntimeException rollbackFailure) {
                failure.addSuppressed(rollbackFailure);
            }
        }
    }

    @Override
    public String getDescription() {
        return "포인트 충전 취소 " + String.format("%,d", refund.amountWon()) + "원";
    }
}
