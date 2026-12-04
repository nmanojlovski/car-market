package com.manojlovski.carmarket.repository;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

// Where sponsored cars go in the public search. Whatever the chosen order, as long as enough sponsored cars match
// the filters, the first 3 results are sponsored, at least 5 of the first 10 and at least 7 of the first 20. So a
// sponsored car takes places 1, 2, 3, 6, 9, 14 and 18, unless sponsored cars got far enough on their own in the
// chosen order. Every other car keeps its order, and so do sponsored cars past those 7.
//
// Only the first 20 places are ever changed. Past them come the rest of the cars in the chosen order, without
// the sponsored cars that were moved up.
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SponsoredPlacement {

    // Counting from 1
    static final List<Integer> PLACES = List.of(1, 2, 3, 6, 9, 14, 18);

    // How many places at the top may change
    static final int HEAD = 20;

    // The first places of the results (all of them when fewer than HEAD cars match). movedUp: the sponsored cars
    // taken out of their place in the order to fill a sponsored place. fromOrder: how many cars of the order,
    // leaving out movedUp, are in cars; the next places continue from there.
    public record Head<T>(List<T> cars, Set<String> movedUp, int fromOrder) {
    }

    // inOrder: the first HEAD + PLACES.size() matching cars in the chosen order, or every one if there are
    // fewer. sponsoredInOrder: the first HEAD matching sponsored cars in the same order.
    public static <T> Head<T> head(List<T> inOrder, List<T> sponsoredInOrder, Function<T, String> id,
                                   Predicate<T> isSponsored) {
        List<T> cars = new ArrayList<>();
        Set<String> placed = new HashSet<>();
        Set<String> movedUp = new LinkedHashSet<>();
        int next = 0;
        int nextSponsored = 0;
        int sponsoredPlaced = 0;
        int fromOrder = 0;
        for (int place = 1; place <= HEAD; place++) {
            if (sponsoredPlaced < sponsoredPlacesUpTo(place)) {
                while (nextSponsored < sponsoredInOrder.size()
                        && placed.contains(id.apply(sponsoredInOrder.get(nextSponsored)))) {
                    nextSponsored++;
                }
                if (nextSponsored < sponsoredInOrder.size()) {
                    T car = sponsoredInOrder.get(nextSponsored++);
                    cars.add(car);
                    placed.add(id.apply(car));
                    movedUp.add(id.apply(car));
                    sponsoredPlaced++;
                    continue;
                }
            }
            // A car moved up earlier is passed over when the order reaches it
            while (next < inOrder.size() && placed.contains(id.apply(inOrder.get(next)))) {
                next++;
            }
            if (next == inOrder.size()) {
                break;
            }
            T car = inOrder.get(next++);
            cars.add(car);
            placed.add(id.apply(car));
            fromOrder++;
            if (isSponsored.test(car)) {
                sponsoredPlaced++;
            }
        }
        return new Head<>(cars, movedUp, fromOrder);
    }

    // How many of the places up to this one are for sponsored cars
    private static int sponsoredPlacesUpTo(int place) {
        return (int) PLACES.stream().filter(sponsoredPlace -> sponsoredPlace <= place).count();
    }
}
