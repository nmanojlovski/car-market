package com.manojlovski.carmarket.repository;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

// Cars are named c1, c2... in the chosen order
class SponsoredPlacementTest {

    @Test
    void withoutSponsoredCarsTheOrderStays() {
        SponsoredPlacement.Head<String> head = head(cars(30), Set.of());
        assertThat(head.cars()).isEqualTo(cars(20));
        assertThat(head.movedUp()).isEmpty();
        assertThat(head.fromOrder()).isEqualTo(20);
    }

    @Test
    void sponsoredCarsTakeTheFirstThreePlacesFiveOfTenAndSevenOfTwenty() {
        // The last 8 of 25 are sponsored: 7 are moved up, the 8th keeps its place
        SponsoredPlacement.Head<String> head = head(cars(25), Set.of("c18", "c19", "c20", "c21", "c22", "c23", "c24", "c25"));
        assertThat(head.cars()).containsExactly("c18", "c19", "c20", "c1", "c2", "c21", "c3", "c4", "c22", "c5",
                "c6", "c7", "c8", "c23", "c9", "c10", "c11", "c24", "c12", "c13");
        assertThat(head.movedUp()).containsExactly("c18", "c19", "c20", "c21", "c22", "c23", "c24");
        // The rest continues with c14, c15, c16, c17 and c25
        assertThat(head.fromOrder()).isEqualTo(13);
    }

    @Test
    void sponsoredCarsAlreadyHighKeepTheirPlaceAndCount() {
        // c4 reaches place 4 on its own, which is the 4th sponsored car place 6 asks for
        SponsoredPlacement.Head<String> head = head(cars(30), Set.of("c1", "c2", "c3", "c4", "c30"));
        assertThat(head.cars().subList(0, 8)).containsExactly("c1", "c2", "c3", "c4", "c5", "c6", "c7", "c8");
        assertThat(head.cars().get(8)).as("the 5th sponsored car, at place 9").isEqualTo("c30");
    }

    @Test
    void withFewSponsoredCarsTheRestFollowTheOrder() {
        SponsoredPlacement.Head<String> head = head(cars(5), Set.of("c5"));
        assertThat(head.cars()).containsExactly("c5", "c1", "c2", "c3", "c4");
        assertThat(head.fromOrder()).isEqualTo(4);
    }

    private static SponsoredPlacement.Head<String> head(List<String> inOrder, Set<String> sponsored) {
        List<String> firstOfOrder = inOrder.subList(0, Math.min(inOrder.size(),
                SponsoredPlacement.HEAD + SponsoredPlacement.PLACES.size()));
        List<String> sponsoredInOrder = inOrder.stream().filter(sponsored::contains).limit(SponsoredPlacement.HEAD).toList();
        return SponsoredPlacement.head(firstOfOrder, sponsoredInOrder, Function.identity(), sponsored::contains);
    }

    private static List<String> cars(int count) {
        return IntStream.rangeClosed(1, count).mapToObj(number -> "c" + number).toList();
    }
}
