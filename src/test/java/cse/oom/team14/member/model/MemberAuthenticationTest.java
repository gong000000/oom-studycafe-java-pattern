package cse.oom.team14.member.model;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberAuthenticationTest {
    @Test
    void registeredMemberCanAuthenticateAfterReload() throws Exception {
        char[] password = "member-test-passphrase".toCharArray();
        Member member = Member.registered("member-a", "시연 회원", "010-0000-0000", password);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream stream = new ObjectOutputStream(bytes)) {
            stream.writeObject(member);
        }
        Member restored;
        try (ObjectInputStream stream = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            restored = (Member) stream.readObject();
        }
        MemberRegistry registry = new MemberRegistry(List.of(restored));

        assertSame(restored, registry.authenticate("member-a", password).orElseThrow());
        assertTrue(registry.authenticate("member-a", "other-test-passphrase".toCharArray()).isEmpty());
        assertTrue(registry.authenticate("member-b", password).isEmpty());
        assertFalse(restored.isAdmin());
    }

    @Test
    void oldMemberPhoneIsNotALoginCredential() {
        Member oldMember = new Member("legacy", "기존 회원", "010-0000-0000");
        MemberRegistry registry = new MemberRegistry(List.of(oldMember));

        assertSame(oldMember, registry.find("legacy").orElseThrow());
        assertFalse(oldMember.isAdmin());
        assertTrue(registry.authenticate("legacy", oldMember.getPhone().toCharArray()).isEmpty());
    }

    @Test
    void explicitBootstrapCreatesOnlyOneAdministrator() {
        MemberRegistry registry = new MemberRegistry();
        char[] password = "manager-test-passphrase".toCharArray();
        Member admin = registry.bootstrapAdministrator("manager", password).orElseThrow();

        assertTrue(admin.isAdmin());
        assertSame(admin, registry.authenticate("manager", password).orElseThrow());
        assertTrue(registry.bootstrapAdministrator("other-manager", password).isEmpty());
        assertEquals(1, registry.size());
    }

    @Test
    void bootstrapCannotClaimAnExistingMemberId() {
        Member member = new Member("taken", "기존 회원", "010-0000-0000");
        MemberRegistry registry = new MemberRegistry(List.of(member));

        assertThrows(IllegalArgumentException.class,
                () -> registry.bootstrapAdministrator("taken", "manager-test-passphrase".toCharArray()));
        assertSame(member, registry.find("taken").orElseThrow());
        assertFalse(member.isAdmin());
    }
}
