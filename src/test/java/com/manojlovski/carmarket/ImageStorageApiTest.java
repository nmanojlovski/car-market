package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarPhotoResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.images.ImageCleanup;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE;

// The files behind photos and logos (in the tests a throwaway folder, as locally without R2) are stored and
// deleted together with their rows, and the daily cleanup removes any left behind
class ImageStorageApiTest extends IntegrationTest {

    @Autowired
    private ImageCleanup imageCleanup;

    @Test
    void aRefusedUploadLeavesNoFiles() throws IOException {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000.00"));
        List<String> before = filesOfCar(carId);

        // The first photo is fine and stored at once; the second is refused, so neither is kept
        assertThat(uploadPhotos(seller, carId, PNG, "not an image".getBytes()).getStatusCode())
                .isEqualTo(UNSUPPORTED_MEDIA_TYPE);
        assertThat(filesOfCar(carId)).containsExactlyInAnyOrderElementsOf(before);
    }

    @Test
    void deletingASellerProfileDeletesItsPhotosAndLogo() {
        User company = signUp();
        String customerId = createCompany(company);
        List<CarPhotoResponse> photos = photosOf(createCar(company, new BigDecimal("9000.00")));
        String logoUrl = uploadLogo(company, customerId);
        assertThat(stored(logoUrl)).isTrue();

        assertThat(send(company, DELETE, "/api/customers/" + customerId, null)).isEqualTo(OK);
        assertThat(photos).allSatisfy(photo -> assertThat(stored(photo.url())).isFalse());
        assertThat(stored(logoUrl)).isFalse();
    }

    @Test
    void deletingAnAccountDeletesItsPhotosAndLogo() {
        User company = signUp();
        String customerId = createCompany(company);
        List<CarPhotoResponse> photos = photosOf(createCar(company, new BigDecimal("9000.00")));
        String logoUrl = uploadLogo(company, customerId);

        assertThat(send(company, DELETE, "/api/accounts/" + company.accountId(), null)).isEqualTo(OK);
        assertThat(photos).allSatisfy(photo -> assertThat(stored(photo.url())).isFalse());
        assertThat(stored(logoUrl)).isFalse();
    }

    @Test
    void theCleanupDeletesOldFilesNothingUses() throws IOException {
        User seller = signUp();
        createCustomer(seller);
        CarPhotoResponse used = photosOf(createCar(seller, new BigDecimal("9000.00"))).getFirst();
        Path leftOver = IMAGES.resolve("cars/left-over/photo.jpg");
        Path justStored = IMAGES.resolve("cars/just-stored/photo.jpg");
        Files.createDirectories(leftOver.getParent());
        Files.write(leftOver, JPEG);
        Files.createDirectories(justStored.getParent());
        Files.write(justStored, JPEG);
        FileTime twoDaysAgo = FileTime.from(Instant.now().minus(Duration.ofDays(2)));
        Files.setLastModifiedTime(leftOver, twoDaysAgo);
        Files.setLastModifiedTime(IMAGES.resolve(used.url().substring("/images/".length())), twoDaysAgo);

        imageCleanup.deleteUnused();

        assertThat(leftOver).doesNotExist();
        assertThat(justStored).as("may still be getting its row").exists();
        assertThat(stored(used.url())).as("a photo uses it").isTrue();
    }

    private List<CarPhotoResponse> photosOf(String carId) {
        return rest.getForObject("/api/cars/" + carId, CarResponse.class).getPhotos();
    }

    private List<String> filesOfCar(String carId) throws IOException {
        Path folder = IMAGES.resolve("cars/" + carId);
        if (!Files.exists(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString()).toList();
        }
    }

    private String createCompany(User user) {
        return as(user).postForEntity("/api/customers", Map.of("name", "Company " + user.username(),
                "sellerType", "COMPANY"), CustomerResponse.class).getBody().getId();
    }

    private String uploadLogo(User user, String customerId) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(PNG) {
            @Override
            public String getFilename() {
                return "logo";
            }
        });
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return as(user).exchange("/api/customers/" + customerId + "/logo", PUT, new HttpEntity<>(body, headers),
                CustomerResponse.class).getBody().getLogoUrl();
    }
}
