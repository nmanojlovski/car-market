package com.manojlovski.carmarket.images;

import java.time.Instant;
import java.util.Collection;
import java.util.function.Consumer;

// Where car photos, their thumbnails and company logos are kept: Cloudflare R2 in production (R2ImageStorage), a
// folder on this computer otherwise (LocalImageStorage). The database only keeps each file's key, such as
// "cars/{carId}/{photoId}.jpg". Browsers load the files from url(key), not through the API. Use ImageFiles,
// which ties storing and deleting to the database transaction, rather than this directly.
public interface ImageStorage {

    // Every file is stored once under a key of its own and never changed, so it may be cached for good
    void put(String key, byte[] data, String contentType);

    // Keys that aren't there are fine
    void delete(Collection<String> keys);

    // Where browsers load it from: a full address for R2, an address on this site for the local folder
    String url(String key);

    // Every stored file, for ImageCleanup
    void forEach(Consumer<StoredImage> action);

    record StoredImage(String key, Instant storedAt) {
    }
}
