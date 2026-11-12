package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import java.io.IOException;
import java.util.List;

public interface MemberStore {
    void saveMembers(List<Member> members) throws IOException;
    List<Member> loadMembers() throws IOException, ClassNotFoundException;
}
