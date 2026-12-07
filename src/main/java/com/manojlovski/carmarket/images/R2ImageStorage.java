package com.manojlovski.carmarket.images;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.time.Duration;
import java.util.Collection;
import java.util.function.Consumer;

// Cloudflare R2, which speaks the S3 protocol. Browsers load the files from the bucket's public address
// (R2_PUBLIC_URL, e.g. https://photos.mycars.mk), never through this app. See the README's "Photos and logos".
public class R2ImageStorage implements ImageStorage {

    // Browsers keep a file for a year: its key never gets other content. Cloudflare's own cache keeps it a day,
    // so a deleted photo stops being served within a day.
    static final String CACHE_CONTROL = "public, max-age=31536000, s-maxage=86400, immutable";

    private final S3Client client;
    private final String bucket;
    private final String publicUrl;

    public R2ImageStorage(String endpoint, String accessKeyId, String secretAccessKey, String bucket, String publicUrl) {
        this.client = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                // R2 has no regions; the SDK needs one all the same
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .forcePathStyle(true)
                // The whole file, signed in one go: no aws-chunked uploads, which S3 look-alikes take unevenly
                .serviceConfiguration(S3Configuration.builder().chunkedEncodingEnabled(false).build())
                // Newer SDKs add checksums R2 doesn't take on every request; only where S3 itself demands them
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                // A seller is waiting on the upload: give up rather than hang
                .overrideConfiguration(configuration -> configuration
                        .apiCallTimeout(Duration.ofSeconds(30))
                        .apiCallAttemptTimeout(Duration.ofSeconds(10)))
                .build();
        this.bucket = bucket;
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    @Override
    public void put(String key, byte[] data, String contentType) {
        client.putObject(PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType(contentType)
                        .cacheControl(CACHE_CONTROL)
                        .build(),
                RequestBody.fromBytes(data));
    }

    // One at a time: a car has at most 20 files, and S3's bulk delete needs checksums R2 has handled unevenly
    @Override
    public void delete(Collection<String> keys) {
        for (String key : keys) {
            client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
        }
    }

    @Override
    public String url(String key) {
        return publicUrl + "/" + key;
    }

    @Override
    public void forEach(Consumer<StoredImage> action) {
        client.listObjectsV2Paginator(ListObjectsV2Request.builder().bucket(bucket).build())
                .contents()
                .forEach(object -> action.accept(new StoredImage(object.key(), object.lastModified())));
    }
}
