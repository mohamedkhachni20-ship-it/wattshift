package dev.mkhachni.wattshift;

import dev.mkhachni.wattshift.Planner.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlannerTest {
    @Test void reservesCleanestHoursForHeaviestJob() {
        var result = Planner.compare(new Request(List.of(500, 10, 100),
            List.of(new Job("A", 1, 100, 0, 3), new Job("B", 1, 2000, 0, 3))));
        assertEquals(30000, result.optimized().milligrams());
        assertEquals(70000, result.early().milligrams());
        assertEquals("B", result.optimized().slots().getFirst().name());
    }

    @Test void respectsReleaseAndDeadline() {
        var plan = Planner.compare(new Request(List.of(0, 90, 30, 0),
            List.of(new Job("A", 2, 900, 1, 3))));
        assertEquals(List.of(new Slot("A", 1, 3, 108000)), plan.optimized().slots());
    }

    @Test void rejectsConflicts() {
        assertThrows(IllegalStateException.class, () -> Planner.compare(new Request(List.of(1, 2),
            List.of(new Job("A", 2, 3, 0, 2), new Job("B", 1, 2, 0, 2)))));
    }

    @Test void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> Planner.compare(
            new Request(List.of(-1), List.of(new Job("A", 1, 10, 0, 1)))));
    }

    @Test void matchesExhaustiveSearchOverTwoJobs() {
        Random random = new Random(53);
        for (int n = 0; n < 100; n++) {
            var grid = random.ints(6, 0, 801).boxed().toList();
            long expected = Long.MAX_VALUE;
            for (int a = 0; a <= 4; a++) {
                for (int b = 1; b <= 4; b++) {
                    if (a == b || a + 1 == b) continue;
                    expected = Math.min(expected, 250L * (grid.get(a) + grid.get(a + 1)) + 900L * grid.get(b));
                }
            }
            var result = Planner.compare(new Request(grid, List.of(
                new Job("A", 2, 250, 0, 6), new Job("B", 1, 900, 1, 5))));
            assertEquals(expected, result.optimized().milligrams());
        }
    }
}
