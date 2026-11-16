package cse.oom.team14.seat.state;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SeatStatesTest {
    @Test
    void everyStatusHasExactlyOneState() {
        assertEquals(SeatStatus.values().length, SeatStates.all().size());
        Set<SeatStatus> statuses = SeatStates.all().stream()
                .map(SeatState::status)
                .collect(Collectors.toSet());
        assertEquals(Set.copyOf(Arrays.asList(SeatStatus.values())), statuses);
    }
}
