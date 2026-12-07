package com.manojlovski.carmarket.images;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.imageio.ImageIO;
import javax.sql.DataSource;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// Migrations V17 to V19 on a database as it was before: photos (with and without a thumbnail) and a logo in the
// database end up as files, with their keys in the rows, and the old columns are gone
class CopyImagesToStorageTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F'};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13};

    @TempDir
    private Path folder;

    private EmbeddedPostgres postgres;
    private DataSource dataSource;
    private JdbcTemplate jdbc;

    @BeforeEach
    void databaseBeforeTheMove() throws IOException {
        postgres = EmbeddedPostgres.start();
        dataSource = postgres.getPostgresDatabase();
        jdbc = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).target("16").load().migrate();

        jdbc.update("INSERT INTO customer (id, name, seller_type, logo_updated_at, created_at, updated_at)"
                + " VALUES ('s1', 'Auto Plus', 'COMPANY', now(), now(), now())");
        jdbc.update("INSERT INTO customer_logo (customer_id, content_type, data) VALUES ('s1', 'image/png', ?)", (Object) PNG);
        jdbc.update("INSERT INTO car (id, brand, model, color, year, price, currency, customer_id, created_at, updated_at)"
                + " VALUES ('c1', 'Audi', 'A4', 'Black', 2019, 9000, 'EUR', 's1', now(), now())");
        // A big photo from before thumbnails existed (none yet), and a small one that needs none (empty)
        jdbc.update("INSERT INTO car_photo (id, car_id, content_type, data, thumbnail, sort_order, created_at, updated_at)"
                + " VALUES ('p1', 'c1', 'image/jpeg', ?, NULL, 1, now(), now())", (Object) bigJpeg());
        jdbc.update("INSERT INTO car_photo (id, car_id, content_type, data, thumbnail, sort_order, created_at, updated_at)"
                + " VALUES ('p2', 'c1', 'image/jpeg', ?, ?, 2, now(), now())", JPEG, new byte[0]);
    }

    @AfterEach
    void stop() throws IOException {
        postgres.close();
    }

    @Test
    void theImagesMoveToFilesAndTheColumnsGo() throws IOException {
        LocalImageStorage storage = new LocalImageStorage(folder);
        Flyway.configure().dataSource(dataSource).javaMigrations(new CopyImagesToStorage(storage)).load().migrate();

        Map<String, Object> big = jdbc.queryForMap("SELECT storage_key, thumbnail_key FROM car_photo WHERE id = 'p1'");
        assertThat(big.get("storage_key")).isEqualTo("cars/c1/p1.jpg");
        assertThat(big.get("thumbnail_key")).as("made now").isEqualTo("cars/c1/p1-small.jpg");
        assertThat(ImageIO.read(new ByteArrayInputStream(Files.readAllBytes(folder.resolve("cars/c1/p1-small.jpg"))))
                .getWidth()).isEqualTo(640);

        Map<String, Object> small = jdbc.queryForMap("SELECT storage_key, thumbnail_key FROM car_photo WHERE id = 'p2'");
        assertThat(Files.readAllBytes(folder.resolve((String) small.get("storage_key")))).isEqualTo(JPEG);
        assertThat(small.get("thumbnail_key")).isNull();

        String logoKey = jdbc.queryForObject("SELECT logo_key FROM customer WHERE id = 's1'", String.class);
        assertThat(logoKey).startsWith("logos/s1/").endsWith(".png");
        assertThat(Files.readAllBytes(folder.resolve(logoKey))).isEqualTo(PNG);

        assertThat(columns("car_photo")).doesNotContain("data", "thumbnail").contains("storage_key");
        assertThat(columns("customer")).doesNotContain("logo_updated_at");
        assertThat(jdbc.queryForObject("SELECT to_regclass('customer_logo') IS NULL", Boolean.class)).isTrue();
    }

    private java.util.List<String> columns(String table) {
        return jdbc.queryForList("SELECT column_name FROM information_schema.columns WHERE table_name = ?",
                String.class, table);
    }

    private static byte[] bigJpeg() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1600, 1000, BufferedImage.TYPE_INT_RGB), "jpg", bytes);
        return bytes.toByteArray();
    }
}
