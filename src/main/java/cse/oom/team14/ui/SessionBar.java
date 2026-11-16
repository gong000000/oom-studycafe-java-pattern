package cse.oom.team14.ui;

import cse.oom.team14.member.model.Member;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

final class SessionBar extends JPanel {
    interface Actions {
        void login();
        void registerMember();
        void logout();
        void activateLegacyMember();
    }

    private final JLabel account = new JLabel("로그인이 필요합니다");
    private final JButton login = new JButton("로그인");
    private final JButton register = new JButton("회원 등록");
    private final JButton logout = new JButton("로그아웃");
    private final JButton activateLegacyMember = new JButton("기존 회원 활성화");

    SessionBar(Actions actions) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 4));
        login.addActionListener(e -> actions.login());
        register.addActionListener(e -> actions.registerMember());
        logout.addActionListener(e -> actions.logout());
        activateLegacyMember.addActionListener(e -> actions.activateLegacyMember());
        add(account);
        add(login);
        add(register);
        add(logout);
        add(activateLegacyMember);
    }

    void setMember(Member member) {
        boolean logged = member != null;
        if (member == null) {
            account.setText("로그인이 필요합니다");
        } else if (member.isAdmin()) {
            account.setText("매장 관리자: " + member.getMemberId());
        } else {
            String name = member.getName() == null || member.getName().isBlank()
                    ? member.getMemberId() : member.getName();
            account.setText("회원: " + member.getMemberId() + " (" + name + ")");
        }
        login.setEnabled(!logged);
        register.setEnabled(!logged);
        logout.setEnabled(logged);
        activateLegacyMember.setVisible(logged && member.isAdmin());
    }
}
