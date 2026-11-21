package cse.oom.team14.seat.model;

import cse.oom.team14.seat.state.SeatStatus;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public abstract class SeatGroup<C extends SeatComponent> implements SeatComponent {
    private final String name;
    private final List<C> children = new ArrayList<>();

    SeatGroup(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name must not be blank");
        this.name = name;
    }

    abstract int keyOf(C child);

    final void addChild(C child) {
        if (child == null) throw new IllegalArgumentException("child must not be null");
        for (C existing : children) {
            if (keyOf(existing) == keyOf(child)) {
                throw new IllegalArgumentException(name + "에 같은 번호의 항목이 이미 있습니다: " + keyOf(child));
            }
        }
        children.add(child);
        children.sort(Comparator.comparingInt(this::keyOf));
    }

    static int positive(int value, String field) {
        if (value <= 0) throw new IllegalArgumentException(field + " must be positive");
        return value;
    }

    public final List<C> getChildren() { return List.copyOf(children); }

    @Override public final String getName() { return name; }

    @Override
    public final int seatCount() {
        int total = 0;
        for (C child : children) total += child.seatCount();
        return total;
    }

    @Override
    public final int getCapacity() {
        int total = 0;
        for (C child : children) total += child.getCapacity();
        return total;
    }

    @Override
    public final long getSurchargeWon() {
        long total = 0;
        for (C child : children) total += child.getSurchargeWon();
        return total;
    }

    @Override
    public final Map<SeatStatus, Integer> statusCounts() {
        return StatusCounts.sum(children);
    }

    @Override
    public final List<Seat> seats() {
        List<Seat> all = new ArrayList<>();
        for (C child : children) all.addAll(child.seats());
        return List.copyOf(all);
    }
}
