package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.AdminReportResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.images.ImageCheck;
import com.manojlovski.carmarket.images.PhotoChecks;
import com.manojlovski.carmarket.model.enums.ReportReason;
import com.manojlovski.carmarket.repository.CarRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.OK;

// The photo check (PhotoChecks) with a stand-in for OpenAI that judges a picture by its kind: JPEG is fine, PNG is
// refused, WebP is doubtful. A refused one turns the whole upload away and the admins get a report of the try; a
// doubtful one goes on the site and the admins get a report about it.
class PhotoCheckApiTest extends IntegrationTest {

    private record ReportPage(List<AdminReportResponse> items, int page, int size, long totalItems, int totalPages) {
    }

    @TestBean
    private ImageCheck imageCheck;

    @Autowired
    private CarRepository carRepository;

    static ImageCheck imageCheck() {
        return (image, contentType) -> switch (contentType) {
            case "image/png" -> new ImageCheck.Result(ImageCheck.Verdict.REFUSED, "sexual 0.97");
            case "image/webp" -> new ImageCheck.Result(ImageCheck.Verdict.DOUBTFUL, "violence 0.55");
            default -> ImageCheck.Result.FINE;
        };
    }

    @Test
    void aRefusedPhotoTurnsTheWholeListingAwayAndTheAdminsSeeTheTry() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        String customerId = createCustomer(seller);
        ResponseEntity<Map> refused = as(seller).postForEntity("/api/cars",
                carForm(carBody("Audi", new BigDecimal("9000.00")), JPEG, PNG), Map.class);

        assertThat(refused.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(refused.getBody().get("message")).isEqualTo(PhotoChecks.PHOTO_REFUSED.formatted(2));
        assertThat(carRepository.countByCustomerId(customerId)).isZero();

        AdminReportResponse report = reportsAbout(admin, seller).getFirst();
        assertThat(report.getReason()).isEqualTo(ReportReason.PHOTO_REFUSED);
        assertThat(report.getReporterAccountId()).as("no reporter").isNull();
        assertThat(report.getCarId()).as("the car was never listed").isNull();
        assertThat(report.getDescription()).isEqualTo(
                "Photo check refused new photos for the 2019 Audi A4: photo 2: sexual 0.97. Nothing of that upload was saved.");
    }

    @Test
    void everyTryIsReportedForAListedCar() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000.00"));

        for (int i = 0; i < 2; i++) {
            assertThat(as(seller).postForEntity("/api/cars/" + carId + "/photos", photosForm(PNG), String.class)
                    .getStatusCode()).isEqualTo(BAD_REQUEST);
        }
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).getPhotos()).hasSize(1);

        List<AdminReportResponse> reports = reportsAbout(admin, seller);
        assertThat(reports).hasSize(2).allSatisfy(report -> {
            assertThat(report.getReason()).isEqualTo(ReportReason.PHOTO_REFUSED);
            assertThat(report.getCarId()).as("a car that was there before").isEqualTo(carId);
        });
    }

    @Test
    void aDoubtfulPhotoGoesOnTheSiteAndToTheAdmins() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000.00"));

        ResponseEntity<CarResponse> added = as(seller).postForEntity("/api/cars/" + carId + "/photos",
                photosForm(JPEG, WEBP), CarResponse.class);
        assertThat(added.getStatusCode()).isEqualTo(OK);
        assertThat(added.getBody().getPhotos()).hasSize(3);

        AdminReportResponse report = reportsAbout(admin, seller).getFirst();
        assertThat(report.getReason()).isEqualTo(ReportReason.PHOTO_CHECK);
        assertThat(report.getCarId()).isEqualTo(carId);
        assertThat(report.getReporterAccountId()).as("no reporter").isNull();
        assertThat(report.getDescription()).isEqualTo("Photo check, new photos: photo 2: violence 0.55");
    }

    @Test
    void logosAreCheckedToo() {
        User admin = makeAdmin(signUp());
        User company = signUp();
        String customerId = as(company).postForObject("/api/customers",
                Map.of("name", "Company " + company.username(), "sellerType", "COMPANY"), CustomerResponse.class).getId();

        ResponseEntity<Map> refused = as(company).exchange("/api/customers/" + customerId + "/logo", PUT,
                logoForm(PNG), Map.class);
        assertThat(refused.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(refused.getBody().get("message")).isEqualTo(PhotoChecks.LOGO_REFUSED);
        assertThat(reportsAbout(admin, company)).singleElement().satisfies(report -> {
            assertThat(report.getReason()).isEqualTo(ReportReason.PHOTO_REFUSED);
            assertThat(report.getDescription()).isEqualTo("Photo check refused a new logo: sexual 0.97. It wasn't saved.");
        });

        assertThat(as(company).exchange("/api/customers/" + customerId + "/logo", PUT, logoForm(WEBP), String.class)
                .getStatusCode()).isEqualTo(OK);
        AdminReportResponse report = reportsAbout(admin, company).stream()
                .filter(found -> found.getReason() == ReportReason.PHOTO_CHECK).findFirst().orElseThrow();
        assertThat(report.getCarId()).isNull();
        assertThat(report.getDescription()).isEqualTo("Photo check, new logo: violence 0.55");
    }

    @Test
    void usersCantMakePhotoCheckReports() {
        User reporter = signUp();
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000.00"));

        for (String reason : List.of("PHOTO_CHECK", "PHOTO_REFUSED")) {
            ResponseEntity<Map> refused = as(reporter).postForEntity("/api/reports",
                    Map.of("carId", carId, "reason", reason), Map.class);
            assertThat(refused.getStatusCode()).isEqualTo(BAD_REQUEST);
            assertThat(refused.getBody().get("message")).isEqualTo("Choose another reason");
        }
        assertThat(as(reporter).postForEntity("/api/reports", Map.of("carId", carId, "reason", "SPAM"), String.class)
                .getStatusCode()).isEqualTo(CREATED);
    }

    private List<AdminReportResponse> reportsAbout(User admin, User reported) {
        return as(admin).getForObject("/api/admin/reports?size=50", ReportPage.class).items().stream()
                .filter(report -> reported.accountId().equals(report.getReportedAccountId()))
                .toList();
    }

    private static HttpEntity<MultiValueMap<String, Object>> photosForm(byte[]... images) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        addFiles(body, images);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return new HttpEntity<>(body, headers);
    }

    private static HttpEntity<MultiValueMap<String, Object>> logoForm(byte[] image) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(image) {
            @Override
            public String getFilename() {
                return "logo";
            }
        });
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return new HttpEntity<>(body, headers);
    }
}
