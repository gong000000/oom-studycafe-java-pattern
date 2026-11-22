package cse.oom.team14.member.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MemberPointsTest {
    @Test
    void registeredMemberStartsWithWelcomePoints() {
        Member member = Member.registered("member", "회원", "010-0000-0000", "password123".toCharArray());

        assertEquals(Member.WELCOME_POINTS_WON, member.getPointBalanceWon());
        assertFalse(member.isAdmin());
    }

    @Test
    void administratorHasNoWelcomePoints() {
        Member admin = Member.administrator("admin", "password123".toCharArray());

        assertEquals(0, admin.getPointBalanceWon());
        assertTrue(admin.isAdmin());
    }

    @Test
    void pointsCanBeAddedAndDeducted() {
        Member member = Member.registered("member", "회원", "010-0000-0000", "password123".toCharArray());
        member.addPointsWon(5_000);
        member.deductPointsWon(12_000);

        assertEquals(3_000, member.getPointBalanceWon());
        assertThrows(IllegalArgumentException.class, () -> member.addPointsWon(0));
        assertThrows(IllegalArgumentException.class, () -> member.deductPointsWon(0));
        assertThrows(IllegalStateException.class, () -> member.deductPointsWon(4_000));
        assertEquals(3_000, member.getPointBalanceWon());
    }
}
