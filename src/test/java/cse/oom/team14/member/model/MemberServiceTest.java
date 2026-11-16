package cse.oom.team14.member.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberServiceTest {
    private final MemberRegistry registry = new MemberRegistry();
    private final MemberService service = new MemberService(registry);

    @Test
    void registersAndAuthenticatesAMember() {
        char[] password = "password-123".toCharArray();
        Member member = service.register("member-a", "회원 A", "010", password);

        assertEquals(member, service.authenticate("member-a", password));
        assertTrue(registry.find("member-a").isPresent());
    }

    @Test
    void rejectsUnknownCredentials() {
        char[] password = "password-123".toCharArray();

        assertThrows(IllegalArgumentException.class, () -> service.authenticate("missing", password));
    }
}
