package cse.oom.team14.member.model;

/** 회원 인증·등록·등록 롤백을 제공한다. */
public final class MemberService {
    private final MemberRegistry members;

    public MemberService(MemberRegistry members) {
        if (members == null) throw new IllegalArgumentException("회원 저장소가 필요합니다.");
        this.members = members;
    }

    public Member authenticate(String memberId, char[] password) {
        return members.authenticate(memberId, password)
                .orElseThrow(() -> new IllegalArgumentException("ID 또는 비밀번호를 확인하세요."));
    }

    public Member register(String memberId, String name, String phone, char[] password) {
        Member member = Member.registered(memberId, name, phone, password);
        members.register(member);
        return member;
    }

    public void rollbackRegistration(Member member) {
        if (member != null) members.remove(member);
    }
}
