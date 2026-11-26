package cse.oom.team14.member.model;

import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** 회원 정보·포인트·PBKDF2 비밀번호를 관리한다. */
public class Member implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int PASSWORD_ITERATIONS = 600_000;
    private static final int MAX_PASSWORD_LENGTH = 1024;
    public static final long WELCOME_POINTS_WON = 10_000;
    private final String memberId;
    private final String name;
    private final String phone;
    private final boolean admin;
    private final byte[] passwordSalt;
    private final byte[] passwordHash;
    private long pointBalanceWon;

    public Member(String memberId, String name, String phone) {
        this(memberId, name, phone, false, null);
    }

    private Member(String memberId, String name, String phone, boolean admin, char[] password) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        if (!admin && (phone == null || phone.isBlank())) {
            throw new IllegalArgumentException("전화번호가 필요합니다.");
        }
        this.memberId = memberId;
        this.name = name;
        this.phone = phone;
        this.admin = admin;
        this.pointBalanceWon = admin ? 0 : WELCOME_POINTS_WON;
        if (password == null) {
            this.passwordSalt = null;
            this.passwordHash = null;
        } else {
            this.passwordSalt = new byte[16];
            RANDOM.nextBytes(this.passwordSalt);
            this.passwordHash = derivePassword(password, this.passwordSalt);
        }
    }

    public static Member registered(String memberId, String name, String phone, char[] password) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("이름이 필요합니다.");
        validateNewPassword(password);
        return new Member(memberId, name, phone, false, password);
    }

    static Member administrator(String memberId, char[] password) {
        validateNewPassword(password);
        return new Member(memberId, "매장 관리자", null, true, password);
    }

    private static void validateNewPassword(char[] password) {
        if (password == null || password.length < 8 || password.length > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("비밀번호는 8자 이상 1024자 이하로 입력하세요.");
        }
    }

    boolean matchesPassword(char[] password) {
        if (passwordHash == null || passwordSalt == null || password == null
                || password.length < 8 || password.length > MAX_PASSWORD_LENGTH) return false;
        byte[] attemptedHash = derivePassword(password, passwordSalt);
        try {
            return MessageDigest.isEqual(passwordHash, attemptedHash);
        } finally {
            Arrays.fill(attemptedHash, (byte) 0);
        }
    }

    private static byte[] derivePassword(char[] password, byte[] salt) {
        PBEKeySpec key = new PBEKeySpec(password, salt, PASSWORD_ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(key).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("비밀번호를 처리할 수 없습니다.", e);
        } finally {
            key.clearPassword();
        }
    }

    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (memberId == null || memberId.isBlank() || pointBalanceWon < 0
                || (!admin && (phone == null || phone.isBlank()))
                || (passwordSalt == null) != (passwordHash == null)) {
            throw new InvalidObjectException("유효하지 않은 회원 저장 데이터입니다.");
        }
    }

    public String getMemberId() { return memberId; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public boolean isAdmin() { return admin; }

    public long getPointBalanceWon() { return pointBalanceWon; }

    public void addPointsWon(long amountWon) {
        if (amountWon <= 0) throw new IllegalArgumentException("충전 포인트는 1원 이상이어야 합니다.");
        pointBalanceWon = Math.addExact(pointBalanceWon, amountWon);
    }

    public void deductPointsWon(long amountWon) {
        if (amountWon <= 0) throw new IllegalArgumentException("사용 포인트는 1원 이상이어야 합니다.");
        if (pointBalanceWon < amountWon) {
            throw new IllegalStateException("보유 포인트가 부족합니다: " + pointBalanceWon + "원");
        }
        pointBalanceWon -= amountWon;
    }
}
