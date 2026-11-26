package cse.oom.team14.reservation.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** 예약 이력을 보관하고 회원별로 조회한다. */
public final class ReservationHistoryBook implements Serializable {
    private static final long serialVersionUID = 1L;
    private final List<ReservationHistoryEntry> entries = new ArrayList<>();

    public ReservationHistoryBook() {
    }

    public ReservationHistoryBook(Collection<ReservationHistoryEntry> loaded) {
        if (loaded == null) throw new IllegalArgumentException("예약 이력 목록이 필요합니다.");
        loaded.forEach(this::add);
    }

    public void add(ReservationHistoryEntry entry) {
        if (entry == null) throw new IllegalArgumentException("예약 이력이 필요합니다.");
        if (entries.stream().anyMatch(existing -> existing.id().equals(entry.id()))) {
            throw new IllegalStateException("이미 등록된 예약 이력입니다: " + entry.id());
        }
        entries.add(entry);
    }

    public void remove(ReservationHistoryEntry entry) {
        if (!entries.remove(entry)) throw new IllegalStateException("예약 이력 목록에 없는 항목입니다.");
    }

    public List<ReservationHistoryEntry> forMember(String memberId) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        return entries.stream()
                .filter(entry -> entry.memberId().equals(memberId))
                .sorted(Comparator.comparing(ReservationHistoryEntry::recordedAt).reversed())
                .toList();
    }

    public List<ReservationHistoryEntry> all() {
        return entries.stream()
                .sorted(Comparator.comparing(ReservationHistoryEntry::recordedAt).reversed())
                .toList();
    }
}
