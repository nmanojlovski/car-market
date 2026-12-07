package com.manojlovski.carmarket.repository;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

// Where priority (sponsored) cars go in the public search: the first place of every ten (places 1, 11, 21, ...),
// as long as there are priority cars left. Those that match the search come first, then the others, so a priority
// car also shows in searches it doesn't match. Each group is in a random order (from a seed), so no priority car
// is always ahead of the rest. Every other place holds the matching cars in the chosen order, without the priority
// cars already placed. See the README's "Promoting a listing".
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PriorityPlacement {

    // One priority car in every this many places
    public static final int EVERY = 10;

    // What is at a place: the priority car with this index in the queue, or the matching car with this index in
    // the chosen order (leaving out the placed priority cars)
    public record Spot(boolean priority, long index) {
    }

    // How many priority cars get a place, for this many matching cars (matchingPriority of them priority) and
    // otherPriority priority cars that don't match. The others add places at the end, which can make room for
    // more of them.
    public static int placed(long matching, int matchingPriority, int otherPriority) {
        int available = matchingPriority + otherPriority;
        int placed = 0;
        while (true) {
            int next = (int) Math.min(available, (length(matching, matchingPriority, placed) + EVERY - 1) / EVERY);
            if (next == placed) {
                return placed;
            }
            placed = next;
        }
    }

    // How many results there are: the matching cars, and the priority cars placed that don't match
    public static long length(long matching, int matchingPriority, int placed) {
        return matching + Math.max(0, placed - matchingPriority);
    }

    // Counting places from 0
    public static Spot at(long place, int placed) {
        if (place % EVERY == 0 && place / EVERY < placed) {
            return new Spot(true, place / EVERY);
        }
        return new Spot(false, place - Math.min(placed, place / EVERY + 1));
    }

    // The same ids always come out in the same order for the same seed, whatever order they came in.
    // SplittableRandom mixes the seed well: Random gives nearly the same first numbers for seeds 1, 2, 3...
    public static List<String> shuffled(Collection<String> ids, long seed) {
        List<String> list = new ArrayList<>(ids);
        Collections.sort(list);
        Collections.shuffle(list, new SplittableRandom(seed));
        return list;
    }
}
