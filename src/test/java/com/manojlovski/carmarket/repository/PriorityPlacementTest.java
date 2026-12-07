package com.manojlovski.carmarket.repository;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class PriorityPlacementTest {

    @Test
    void oneInEveryTenFirstOfEach() {
        // 30 matching cars, 2 of them priority, and 1 priority car that doesn't match: 3 places (1, 11, 21)
        int placed = PriorityPlacement.placed(30, 2, 1);
        assertThat(placed).isEqualTo(3);
        assertThat(PriorityPlacement.length(30, 2, placed)).as("the one that doesn't match is added").isEqualTo(31);
        List<String> layout = layout(31, placed);
        assertThat(layout).startsWith("P0", "R0", "R1");
        assertThat(layout.get(10)).isEqualTo("P1");
        assertThat(layout.get(20)).isEqualTo("P2");
        assertThat(layout.get(30)).as("no priority cars left").isEqualTo("R27");
    }

    @Test
    void everyMatchingCarIsShownOnce() {
        int placed = PriorityPlacement.placed(57, 3, 10);
        List<String> layout = layout(PriorityPlacement.length(57, 3, placed), placed);
        // The placed matching priority cars are left out of the order
        List<String> regular = layout.stream().filter(spot -> spot.startsWith("R")).toList();
        assertThat(regular).hasSize(57 - Math.min(placed, 3)).doesNotHaveDuplicates();
        assertThat(regular.getLast()).isEqualTo("R" + (regular.size() - 1));
        assertThat(layout.stream().filter(spot -> spot.startsWith("P")).count()).isEqualTo(placed);
    }

    @Test
    void aFewResultsStillStartWithAPriorityCar() {
        assertThat(PriorityPlacement.placed(1, 0, 5)).isEqualTo(1);
        assertThat(layout(PriorityPlacement.length(1, 0, 1), 1)).containsExactly("P0", "R0");
    }

    @Test
    void noMatchesNoPriorityCars() {
        assertThat(PriorityPlacement.placed(0, 0, 5)).isZero();
    }

    @Test
    void theSameSeedGivesTheSameOrder() {
        List<String> ids = IntStream.range(0, 20).mapToObj(i -> "car" + i).toList();
        assertThat(PriorityPlacement.shuffled(ids, 7)).isEqualTo(PriorityPlacement.shuffled(ids.reversed(), 7))
                .containsExactlyInAnyOrderElementsOf(ids);
        assertThat(PriorityPlacement.shuffled(ids, 7)).isNotEqualTo(PriorityPlacement.shuffled(ids, 8));
    }

    private static List<String> layout(long length, int placed) {
        List<String> spots = new ArrayList<>();
        for (long place = 0; place < length; place++) {
            PriorityPlacement.Spot spot = PriorityPlacement.at(place, placed);
            spots.add((spot.priority() ? "P" : "R") + spot.index());
        }
        return spots;
    }
}
