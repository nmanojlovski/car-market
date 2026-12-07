package com.manojlovski.carmarket.images;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

// Deletes stored images no row points to any more: left behind when the app stopped between the database and
// the storage, or when the storage couldn't be reached to delete them (ImageFiles). Once a day.
@Slf4j
@Component
@RequiredArgsConstructor
public class ImageCleanup {

    // A file is stored just before its row is saved, so a new one may have no row yet for a moment
    static final Duration GRACE = Duration.ofDays(1);

    private final ImageStorage storage;
    private final JdbcTemplate jdbc;

    @Scheduled(initialDelay = 1, fixedDelay = 24, timeUnit = TimeUnit.HOURS)
    public void deleteUnused() {
        Instant cutoff = Instant.now().minus(GRACE);
        // Read before listing the storage: a file stored after this, with its row, is too new to be touched
        Set<String> used = new HashSet<>(jdbc.queryForList("""
                SELECT storage_key FROM car_photo
                UNION ALL SELECT thumbnail_key FROM car_photo WHERE thumbnail_key IS NOT NULL
                UNION ALL SELECT logo_key FROM customer WHERE logo_key IS NOT NULL
                """, String.class));
        List<String> unused = new ArrayList<>();
        storage.forEach(image -> {
            if (!used.contains(image.key()) && image.storedAt().isBefore(cutoff)) {
                unused.add(image.key());
            }
        });
        if (!unused.isEmpty()) {
            storage.delete(unused);
            log.info("Deleted {} stored images that no photo or logo uses", unused.size());
        }
    }
}
