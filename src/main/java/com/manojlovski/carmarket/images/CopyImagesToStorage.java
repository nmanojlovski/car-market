package com.manojlovski.carmarket.images;

import com.manojlovski.carmarket.service.impl.PhotoThumbnails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Migration V18, between V17 (new key columns) and V19 (old image columns dropped): copies every photo, its
// thumbnail and every logo from the database into the file storage and records where each went. A Spring bean,
// so it can use the storage; Spring Boot hands it to Flyway. Run once, like any migration. If it fails halfway,
// the transaction undoes the database side and the next start copies everything again; files copied the first
// time and then left without a row are removed by ImageCleanup.
@Slf4j
@Component
@RequiredArgsConstructor
public class CopyImagesToStorage implements JavaMigration {

    private final ImageStorage storage;

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("18");
    }

    @Override
    public String getDescription() {
        return "copy images to storage";
    }

    @Override
    public Integer getChecksum() {
        return null;
    }

    @Override
    public boolean canExecuteInTransaction() {
        return true;
    }

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        int photos = copyPhotos(connection);
        int logos = copyLogos(connection);
        log.info("Copied {} photos and {} logos from the database to the file storage", photos, logos);
    }

    // One photo at a time: each can be 5 MB, and there could be thousands
    private int copyPhotos(Connection connection) throws SQLException {
        List<String> ids = ids(connection, "SELECT id FROM car_photo WHERE storage_key IS NULL");
        for (String id : ids) {
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT car_id, content_type, data, thumbnail FROM car_photo WHERE id = ?")) {
                select.setString(1, id);
                try (ResultSet row = select.executeQuery()) {
                    row.next();
                    String carId = row.getString("car_id");
                    String contentType = row.getString("content_type");
                    byte[] data = row.getBytes("data");
                    byte[] thumbnail = row.getBytes("thumbnail");
                    // Photos from before thumbnails existed have none yet (null); an empty one means none is needed
                    if (thumbnail == null) {
                        thumbnail = PhotoThumbnails.create(data);
                    }

                    String storageKey = ImageFiles.photoKey(carId, id, contentType);
                    storage.put(storageKey, data, contentType);
                    String thumbnailKey = null;
                    if (thumbnail.length > 0) {
                        thumbnailKey = ImageFiles.thumbnailKey(carId, id);
                        storage.put(thumbnailKey, thumbnail, "image/jpeg");
                    }
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE car_photo SET storage_key = ?, thumbnail_key = ? WHERE id = ?")) {
                        update.setString(1, storageKey);
                        update.setString(2, thumbnailKey);
                        update.setString(3, id);
                        update.executeUpdate();
                    }
                }
            }
        }
        return ids.size();
    }

    // Only companies show a logo, but the others are copied too: the seller may become a company again
    private int copyLogos(Connection connection) throws SQLException {
        List<String> ids = ids(connection,
                "SELECT l.customer_id FROM customer_logo l JOIN customer c ON c.id = l.customer_id WHERE c.logo_key IS NULL");
        for (String customerId : ids) {
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT content_type, data FROM customer_logo WHERE customer_id = ?")) {
                select.setString(1, customerId);
                try (ResultSet row = select.executeQuery()) {
                    row.next();
                    String contentType = row.getString("content_type");
                    String key = ImageFiles.logoKey(customerId, contentType);
                    storage.put(key, row.getBytes("data"), contentType);
                    try (PreparedStatement update = connection.prepareStatement(
                            "UPDATE customer SET logo_key = ? WHERE id = ?")) {
                        update.setString(1, key);
                        update.setString(2, customerId);
                        update.executeUpdate();
                    }
                }
            }
        }
        return ids.size();
    }

    private static List<String> ids(Connection connection, String sql) throws SQLException {
        List<String> ids = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                ids.add(rows.getString(1));
            }
        }
        return ids;
    }
}
