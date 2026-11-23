package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

public interface BillQuoter {
    Bill calculate(Member member);
}
