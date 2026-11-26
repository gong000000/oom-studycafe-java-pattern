package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

/** 회원별 청구서 계산 계약이다. */
public interface BillQuoter {
    Bill calculate(Member member);
}
