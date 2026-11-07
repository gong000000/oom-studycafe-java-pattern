package cse.oom.team14.member.model;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MemberRegistryTest {
    @Test
    void registerAndFind() {
        MemberRegistry r = new MemberRegistry();
        Member m = new Member("m1", "홍길동", "010-1111-2222");
        r.register(m);
        assertEquals(1, r.size());
        assertSame(m, r.find("m1").get());
        assertTrue(r.find("nope").isEmpty());
    }

    @Test
    void duplicateIdRejected() {
        MemberRegistry r = new MemberRegistry();
        r.register(new Member("m1", "홍길동", "010"));
        assertThrows(IllegalArgumentException.class, () -> r.register(new Member("m1", "다른사람", "011")));
        assertEquals(1, r.size());
    }

    @Test
    void loadedDuplicatesAreSkipped() {
        Member first = new Member("m1", "첫번째", "010");
        MemberRegistry r = new MemberRegistry(List.of(first, new Member("m1", "중복", "011"), new Member("m2", "김철수", "012")));
        assertEquals(2, r.size());
        assertSame(first, r.find("m1").get());
    }

    @Test
    void nullAndReadOnlyList() {
        MemberRegistry r = new MemberRegistry();
        assertThrows(IllegalArgumentException.class, () -> r.register(null));
        r.register(new Member("m1", "홍길동", "010"));
        List<Member> snapshot = r.getMembers();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(new Member("m2", "x", "1")));
    }
}
