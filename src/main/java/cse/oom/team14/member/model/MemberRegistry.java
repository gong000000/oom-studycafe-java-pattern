package cse.oom.team14.member.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** 회원 목록과 인증·관리자 생성을 담당한다. */
public final class MemberRegistry {
    private final List<Member> members = new ArrayList<>();

    public MemberRegistry() { }

    public MemberRegistry(Collection<Member> loaded) {
        for (Member member : loaded) {
            if (find(member.getMemberId()).isEmpty()) members.add(member);
        }
    }

    public void register(Member member) {
        if (member == null) throw new IllegalArgumentException("member must not be null");
        if (find(member.getMemberId()).isPresent()) {
            throw new IllegalArgumentException("이미 등록된 회원 ID입니다: " + member.getMemberId());
        }
        members.add(member);
    }

    public Optional<Member> find(String memberId) {
        return members.stream().filter(m -> m.getMemberId().equals(memberId)).findFirst();
    }

    public Optional<Member> authenticate(String memberId, char[] password) {
        return find(memberId).filter(member -> member.matchesPassword(password));
    }

    public Optional<Member> bootstrapAdministrator(String memberId, char[] password) {
        if (members.stream().anyMatch(Member::isAdmin)) return Optional.empty();
        Member admin = Member.administrator(memberId, password);
        register(admin);
        return Optional.of(admin);
    }

    public void remove(Member member) {
        members.remove(member);
    }

    public List<Member> getMembers() {
        return Collections.unmodifiableList(new ArrayList<>(members));
    }

    public int size() { return members.size(); }
}
