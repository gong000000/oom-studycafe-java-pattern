package cse.oom.team14.member.model;

import java.io.Serializable;

public class Member implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String memberId;
    private final String name;
    private final String phone;

    public Member(String memberId, String name, String phone) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        if (phone == null || phone.isBlank()) throw new IllegalArgumentException("전화번호가 필요합니다.");
        this.memberId = memberId;
        this.name = name;
        this.phone = phone;
    }

    public String getMemberId() { return memberId; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
}
