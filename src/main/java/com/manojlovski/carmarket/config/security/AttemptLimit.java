package com.manojlovski.carmarket.config.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// Counts attempts for each key (an address, or an address and a username) in a window of time that starts with
// the first one. The attempt that reaches the limit blocks the key for a while; after that the count starts
// over. Kept in memory: a restart forgets everything, and with more than one server each would count on its
// own (see the README's "Limits on logins and sign-ups").
public class AttemptLimit {

    private record Entry(int count, Instant windowStart, Instant blockedUntil) {
    }

    private final Clock clock;
    private final int limit;
    private final Duration window;
    private final Duration block;
    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();

    public AttemptLimit(Clock clock, int limit, Duration window, Duration block) {
        this.clock = clock;
        this.limit = limit;
        this.window = window;
        this.block = block;
    }

    // How long the key still has to wait, or empty when it may try now
    public Optional<Duration> blockedFor(String key) {
        Entry entry = entries.get(key);
        Instant now = clock.instant();
        if (entry == null || entry.blockedUntil() == null || !now.isBefore(entry.blockedUntil())) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(now, entry.blockedUntil()));
    }

    // Counts one attempt. True when it is the one that blocks the key.
    public boolean count(String key) {
        Instant now = clock.instant();
        boolean[] blocked = {false};
        entries.compute(key, (k, entry) -> {
            Entry current = entry == null || isOver(entry, now) ? new Entry(0, now, null) : entry;
            int count = current.count() + 1;
            if (count >= limit) {
                blocked[0] = true;
                return new Entry(0, now, now.plus(block));
            }
            return new Entry(count, current.windowStart(), current.blockedUntil());
        });
        return blocked[0];
    }

    public void reset(String key) {
        entries.remove(key);
    }

    // Drops the keys whose window and block are both over, so the map doesn't keep every address ever seen
    public void forgetOld() {
        Instant now = clock.instant();
        entries.values().removeIf(entry -> isOver(entry, now));
    }

    private boolean isOver(Entry entry, Instant now) {
        Instant end = entry.blockedUntil() != null ? entry.blockedUntil() : entry.windowStart().plus(window);
        return !now.isBefore(end);
    }
}
