package cse.oom.team14.pass;

import cse.oom.team14.pricing.TimeRange;
import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** 정액권과 사용 이력을 관리한다. */
public final class PeriodPassBook implements Serializable {
    private static final long serialVersionUID = 1L;
    private final List<PeriodPass> passes = new ArrayList<>();
    private final List<PassUsage> usages = new ArrayList<>();

    public PeriodPassBook() {
    }

    public PeriodPassBook(Collection<PeriodPass> passes, Collection<PassUsage> usages) {
        if (passes == null || usages == null) {
            throw new IllegalArgumentException("정액권과 사용 목록이 필요합니다.");
        }
        passes.forEach(this::add);
        usages.forEach(this::addUsage);
    }

    public void add(PeriodPass pass) {
        if (pass == null) throw new IllegalArgumentException("정액권이 필요합니다.");
        if (find(pass.id()).isPresent()) {
            throw new IllegalStateException("이미 등록된 정액권입니다: " + pass.id());
        }
        passes.add(pass);
    }

    public void remove(PeriodPass pass) {
        if (pass == null) throw new IllegalArgumentException("정액권이 필요합니다.");
        if (usages.stream().anyMatch(usage -> usage.passId().equals(pass.id()))) {
            throw new IllegalStateException("사용 이력이 있는 정액권은 삭제할 수 없습니다.");
        }
        if (!passes.remove(pass)) throw new IllegalStateException("정액권 목록에 없는 정액권입니다.");
    }

    public Optional<PeriodPass> find(String passId) {
        if (passId == null || passId.isBlank()) return Optional.empty();
        return passes.stream().filter(pass -> pass.id().equals(passId)).findFirst();
    }

    public PeriodPass require(String passId) {
        return find(passId).orElseThrow(() -> new IllegalArgumentException("정액권을 찾을 수 없습니다: " + passId));
    }

    public List<PeriodPass> passes() {
        return List.copyOf(passes);
    }

    public List<PeriodPass> forMember(String memberId) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        return passes.stream().filter(pass -> pass.memberId().equals(memberId)).toList();
    }

    public List<PeriodPass> activePasses(String memberId, Instant at) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        if (at == null) throw new IllegalArgumentException("기준 시각이 필요합니다.");
        return passes.stream()
                .filter(pass -> pass.memberId().equals(memberId)
                        && pass.isActive(at)
                        && pass.remainingUses() > 0)
                .sorted(Comparator.comparing(PeriodPass::validUntil).thenComparing(PeriodPass::id))
                .toList();
    }

    public Optional<PeriodPass> findActive(String memberId, int weeks, Instant at, TimeRange period) {
        return activePasses(memberId, at).stream()
                .filter(pass -> pass.weeks() == weeks)
                .filter(pass -> pass.covers(period))
                .findFirst();
    }

    public PeriodPass requireActive(String memberId, int weeks, Instant at, TimeRange period) {
        return findActive(memberId, weeks, at, period)
                .orElseThrow(() -> new IllegalStateException(
                        "사용 가능한 " + weeks + "주 정액권이 없습니다. 먼저 정액권을 구매하세요."));
    }

    public PassUsage use(String passId, String reservationId, Instant usedAt) {
        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException("예약 ID가 필요합니다.");
        }
        if (usedAt == null) throw new IllegalArgumentException("사용 시각이 필요합니다.");
        if (usageFor(reservationId).isPresent()) {
            throw new IllegalStateException("이미 정액권을 사용한 예약입니다: " + reservationId);
        }
        PeriodPass pass = require(passId);
        if (!pass.isActive(usedAt)) throw new IllegalStateException("유효 기간이 지난 정액권입니다.");
        if (pass.remainingUses() <= 0) throw new IllegalStateException("정액권 잔여 횟수가 없습니다.");
        replace(pass, pass.withRemainingUses(pass.remainingUses() - 1));
        PassUsage usage = new PassUsage(UUID.randomUUID().toString(), pass.id(), reservationId, usedAt);
        usages.add(usage);
        return usage;
    }

    public Optional<PassUsage> restore(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) return Optional.empty();
        Optional<PassUsage> found = usageFor(reservationId);
        if (found.isEmpty()) return Optional.empty();
        PassUsage usage = found.get();
        PeriodPass pass = require(usage.passId());
        replace(pass, pass.withRemainingUses(pass.remainingUses() + 1));
        usages.remove(usage);
        return Optional.of(usage);
    }

    public void reapply(PassUsage usage) {
        if (usage == null) throw new IllegalArgumentException("정액권 사용 이력이 필요합니다.");
        if (usageFor(usage.reservationId()).isPresent()) {
            throw new IllegalStateException("이미 사용 이력이 있는 예약입니다: " + usage.reservationId());
        }
        PeriodPass pass = require(usage.passId());
        if (pass.remainingUses() <= 0) throw new IllegalStateException("정액권 잔여 횟수가 없습니다.");
        replace(pass, pass.withRemainingUses(pass.remainingUses() - 1));
        usages.add(usage);
    }

    public List<PassUsage> restoreAll() {
        List<PassUsage> restored = new ArrayList<>();
        for (PassUsage usage : List.copyOf(usages)) {
            restore(usage.reservationId()).ifPresent(restored::add);
        }
        return restored;
    }

    public void reapplyAll(Collection<PassUsage> restored) {
        if (restored == null) throw new IllegalArgumentException("복원할 사용 이력이 필요합니다.");
        restored.forEach(this::reapply);
    }

    public Optional<PassUsage> usageFor(String reservationId) {
        if (reservationId == null || reservationId.isBlank()) return Optional.empty();
        return usages.stream().filter(usage -> usage.reservationId().equals(reservationId)).findFirst();
    }

    public List<PassUsage> usages() {
        return List.copyOf(usages);
    }

    private void addUsage(PassUsage usage) {
        if (usage == null) throw new IllegalArgumentException("정액권 사용 이력이 필요합니다.");
        require(usage.passId());
        if (usageFor(usage.reservationId()).isPresent()) {
            throw new IllegalStateException("이미 사용 이력이 있는 예약입니다: " + usage.reservationId());
        }
        usages.add(usage);
    }

    private void replace(PeriodPass expected, PeriodPass updated) {
        int index = passes.indexOf(expected);
        if (index < 0) throw new IllegalStateException("정액권 상태가 변경되었습니다.");
        passes.set(index, updated);
    }
}
