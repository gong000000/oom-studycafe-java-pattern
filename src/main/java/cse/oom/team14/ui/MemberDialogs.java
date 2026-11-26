package cse.oom.team14.ui;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberService;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** 로그인·회원 등록 입력 대화상자다. */
final class MemberDialogs {
    private MemberDialogs() { }

    static Member login(Component parent, MemberService members) {
        JTextField id = new JTextField(12);
        JPasswordField password = new JPasswordField(12);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "회원 또는 관리자 ID", id);
        addField(form, "비밀번호", password);
        if (showForm(parent, form, "로그인") != JOptionPane.OK_OPTION) return null;
        char[] secret = password.getPassword();
        password.setText("");
        try {
            return members.authenticate(id.getText().trim(), secret);
        } finally {
            Arrays.fill(secret, '\0');
        }
    }

    static Member register(Component parent, MemberService members) {
        JTextField id = new JTextField(12);
        JTextField name = new JTextField(12);
        JTextField phone = new JTextField(12);
        JPasswordField password = new JPasswordField(12);
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "회원 ID", id);
        addField(form, "이름", name);
        addField(form, "전화번호", phone);
        addField(form, "비밀번호 (8자 이상)", password);
        if (showForm(parent, form, "회원 등록") != JOptionPane.OK_OPTION) return null;
        char[] secret = password.getPassword();
        password.setText("");
        try {
            return members.register(id.getText().trim(), name.getText().trim(),
                    phone.getText().trim(), secret);
        } finally {
            Arrays.fill(secret, '\0');
        }
    }

    private static void addField(JPanel form, String label, JTextField field) {
        JLabel caption = new JLabel(label);
        caption.setLabelFor(field);
        form.add(caption);
        form.add(field);
    }

    private static int showForm(Component parent, JPanel form, String title) {
        return JOptionPane.showConfirmDialog(parent, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
    }
}
