package com.manojlovski.carmarket.images;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

// Storing and deleting images (ImageStorage) in step with the database. The storage isn't part of a database
// transaction, so:
// - a file is stored right away, and deleted again if the transaction then rolls back;
// - a file is deleted only once the transaction has committed, so a rolled-back delete keeps its file.
// Whatever still slips through (the app stopping halfway, the storage being unreachable) ImageCleanup finds
// later: files no row points to.
@Slf4j
@Component
@RequiredArgsConstructor
public class ImageFiles {

    private final ImageStorage storage;

    public void store(String key, byte[] data, String contentType) {
        storage.put(key, data, contentType);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        deleteQuietly(List.of(key));
                    }
                }
            });
        }
    }

    // Null keys are skipped, so a photo's missing thumbnail can be passed along
    public void deleteAfterCommit(Collection<String> keys) {
        List<String> files = keys.stream().filter(Objects::nonNull).distinct().toList();
        if (files.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteQuietly(files);
                }
            });
        } else {
            deleteQuietly(files);
        }
    }

    // Where browsers load the file from, or null without one
    public String url(String key) {
        return key == null ? null : storage.url(key);
    }

    // ---------- Keys: where each kind of image is kept ----------

    // name is new for every photo (a random UUID), so a key never gets other content
    public static String photoKey(String carId, String name, String contentType) {
        return "cars/" + carId + "/" + name + extension(contentType);
    }

    // Next to its photo; always a JPEG (PhotoThumbnails)
    public static String thumbnailKey(String carId, String name) {
        return "cars/" + carId + "/" + name + "-small.jpg";
    }

    // A new key for every logo, so a new logo is never mistaken for a cached old one
    public static String logoKey(String customerId, String contentType) {
        return "logos/" + customerId + "/" + UUID.randomUUID() + extension(contentType);
    }

    private static String extension(String contentType) {
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
    }

    // The database is right either way: the files left over are found by ImageCleanup
    private void deleteQuietly(Collection<String> keys) {
        try {
            storage.delete(keys);
        } catch (RuntimeException e) {
            log.warn("Couldn't delete the images {}; ImageCleanup will try again", keys, e);
        }
    }
}
