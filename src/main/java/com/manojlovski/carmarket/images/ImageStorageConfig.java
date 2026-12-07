package com.manojlovski.carmarket.images;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.time.Duration;
import java.util.stream.Stream;

// R2 when R2_BUCKET is set (with the other R2_ settings), otherwise the local folder, served at /images/...
@Slf4j
@Configuration
public class ImageStorageConfig {

    @Bean
    public ImageStorage imageStorage(@Value("${app.r2.endpoint:}") String endpoint,
                                     @Value("${app.r2.access-key-id:}") String accessKeyId,
                                     @Value("${app.r2.secret-access-key:}") String secretAccessKey,
                                     @Value("${app.r2.bucket:}") String bucket,
                                     @Value("${app.r2.public-url:}") String publicUrl,
                                     @Value("${app.images.folder:.local-images}") String folder) {
        if (bucket.isBlank()) {
            LocalImageStorage storage = new LocalImageStorage(Path.of(folder));
            log.info("Photos and logos are kept in the folder {}. Set the R2_ settings to keep them in Cloudflare R2, "
                    + "as production needs: a server's own disk (Render's) is wiped with every deploy.", storage.root());
            return storage;
        }
        // Half the settings would fail at the first upload; better to find out now
        if (Stream.of(endpoint, accessKeyId, secretAccessKey, publicUrl).anyMatch(String::isBlank)) {
            throw new IllegalStateException(
                    "With R2_BUCKET set, set R2_ENDPOINT, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY and R2_PUBLIC_URL too");
        }
        log.info("Photos and logos are kept in the R2 bucket {}, served from {}", bucket, publicUrl);
        return new R2ImageStorage(endpoint.strip(), accessKeyId.strip(), secretAccessKey.strip(), bucket.strip(),
                publicUrl.strip());
    }

    // Serves the local folder like R2 would: each file cached for good, since its key never gets other content
    @Bean
    public WebMvcConfigurer localImages(ImageStorage imageStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                if (imageStorage instanceof LocalImageStorage local) {
                    registry.addResourceHandler(LocalImageStorage.URL_PATH + "**")
                            .addResourceLocations(local.root().toUri().toString())
                            .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
                }
            }
        };
    }
}
