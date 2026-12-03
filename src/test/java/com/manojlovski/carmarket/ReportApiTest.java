package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.AdminReportResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.model.enums.ReportReason;
import com.manojlovski.carmarket.model.enums.ReportStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@ExtendWith(OutputCaptureExtension.class)
class ReportApiTest extends IntegrationTest {

    // One page of GET /api/admin/reports
    private record ReportPage(List<AdminReportResponse> items, int page, int size, long totalItems, int totalPages) {
    }

    private record Stats(long accounts, long sellers, long listings, long blockedAccounts, long openReports) {
    }

    @Test
    void usersReportListingsAndSellersAndAdminsSeeWhoReportedWhom(CapturedOutput output) {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        String sellerId = createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000.00"));
        User reporter = signUp();
        long openBefore = stats(admin).openReports();

        assertThat(report(reporter, Map.of("carId", carId, "reason", "WRONG_PHOTOS", "description", "  Not this car  ")))
                .isEqualTo(CREATED);
        assertThat(report(reporter, Map.of("sellerId", sellerId, "reason", "ABUSE"))).isEqualTo(CREATED);
        assertThat(stats(admin).openReports()).as("waiting for an admin").isEqualTo(openBefore + 2);

        List<AdminReportResponse> open = as(admin).getForObject("/api/admin/reports?size=50", ReportPage.class).items();
        AdminReportResponse aboutCar = open.stream().filter(found -> carId.equals(found.getCarId())).findFirst().orElseThrow();
        assertThat(aboutCar.getReporterUsername()).isEqualTo(reporter.username());
        assertThat(aboutCar.getReporterEmail()).isEqualTo(reporter.username() + "@example.com");
        assertThat(aboutCar.getReportedUsername()).isEqualTo(seller.username());
        assertThat(aboutCar.getReportedCustomerId()).isEqualTo(sellerId);
        assertThat(aboutCar.getReportedSellerName()).isEqualTo("Seller " + seller.username());
        assertThat(aboutCar.getReason()).isEqualTo(ReportReason.WRONG_PHOTOS);
        assertThat(aboutCar.getDescription()).isEqualTo("Not this car");
        assertThat(aboutCar.getCarTitle()).isEqualTo("2019 Audi A4");
        assertThat(aboutCar.getCarPhotoIds()).as("so the admin can remove one from the report").hasSize(1);
        assertThat(aboutCar.getStatus()).isEqualTo(ReportStatus.OPEN);
        AdminReportResponse aboutSeller = open.stream()
                .filter(found -> found.getCarId() == null && seller.username().equals(found.getReportedUsername()))
                .findFirst().orElseThrow();
        assertThat(aboutSeller.getReason()).isEqualTo(ReportReason.ABUSE);

        ResponseEntity<AdminReportResponse> resolved = as(admin).exchange(
                "/api/admin/reports/" + aboutCar.getId() + "/resolve", PUT, null, AdminReportResponse.class);
        assertThat(resolved.getStatusCode()).isEqualTo(OK);
        assertThat(resolved.getBody().getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(resolved.getBody().getHandledByUsername()).isEqualTo(admin.username());
        assertThat(resolved.getBody().getHandledAt()).isNotNull();
        ResponseEntity<AdminReportResponse> dismissed = as(admin).exchange(
                "/api/admin/reports/" + aboutSeller.getId() + "/dismiss", PUT, null, AdminReportResponse.class);
        assertThat(dismissed.getBody().getStatus()).isEqualTo(ReportStatus.DISMISSED);
        assertThat(stats(admin).openReports()).isEqualTo(openBefore);
        assertThat(output).contains("admin " + admin.username() + " resolved report " + aboutCar.getId());

        assertThat(reportIds(admin, "OPEN")).doesNotContain(aboutCar.getId(), aboutSeller.getId());
        assertThat(reportIds(admin, "RESOLVED")).contains(aboutCar.getId()).doesNotContain(aboutSeller.getId());
        assertThat(reportIds(admin, "DISMISSED")).contains(aboutSeller.getId());
        assertThat(reportIds(admin, "ALL")).contains(aboutCar.getId(), aboutSeller.getId());
        assertThat(send(admin, GET, "/api/admin/reports?status=LOST", null)).isEqualTo(BAD_REQUEST);

        assertThat(report(reporter, Map.of("carId", carId, "reason", "SOLD")))
                .as("a new report once the first is handled").isEqualTo(CREATED);
    }

    @Test
    void reportsAreChecked() {
        User seller = signUp();
        String sellerId = createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000.00"));
        User reporter = signUp();

        assertThat(rest.postForEntity("/api/reports", Map.of("carId", carId, "reason", "SPAM"), String.class)
                .getStatusCode()).as("a visitor").isEqualTo(UNAUTHORIZED);
        assertThat(report(seller, Map.of("carId", carId, "reason", "SPAM"))).as("their own car").isEqualTo(BAD_REQUEST);
        assertThat(report(seller, Map.of("sellerId", sellerId, "reason", "SPAM"))).as("themselves").isEqualTo(BAD_REQUEST);
        assertThat(report(reporter, Map.of("carId", carId, "reason", "OTHER")))
                .as("something else, without saying what").isEqualTo(BAD_REQUEST);
        assertThat(report(reporter, Map.of("carId", carId, "reason", "BORED"))).as("an unknown reason").isEqualTo(BAD_REQUEST);
        assertThat(report(reporter, Map.of("reason", "SPAM"))).as("nothing to report").isEqualTo(BAD_REQUEST);
        assertThat(report(reporter, Map.of("carId", carId, "sellerId", sellerId, "reason", "SPAM")))
                .as("a car and a seller at once").isEqualTo(BAD_REQUEST);
        assertThat(report(reporter, Map.of("carId", "no-such-car", "reason", "SPAM"))).isEqualTo(NOT_FOUND);

        assertThat(report(reporter, Map.of("carId", carId, "reason", "FRAUD"))).isEqualTo(CREATED);
        assertThat(report(reporter, Map.of("carId", carId, "reason", "SPAM")))
                .as("again while the first is open").isEqualTo(CONFLICT);
        assertThat(report(reporter, Map.of("sellerId", sellerId, "reason", "SPAM")))
                .as("the seller is a separate report").isEqualTo(CREATED);

        assertThat(send(reporter, GET, "/api/admin/reports", null)).isEqualTo(FORBIDDEN);
        assertThat(rest.getForEntity("/api/admin/reports", String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
    }

    @Test
    void reportsOutliveTheReporterAndTheCarButNotTheReportedAccount() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000.00"));
        User reporter = signUp();
        assertThat(report(reporter, Map.of("carId", carId, "reason", "WRONG_INFO"))).isEqualTo(CREATED);
        String reportId = findReport(admin, seller).getId();

        assertThat(send(seller, DELETE, "/api/cars/" + carId, null)).isEqualTo(OK);
        assertThat(send(reporter, DELETE, "/api/accounts/" + reporter.accountId(), null)).isEqualTo(OK);
        AdminReportResponse kept = findReport(admin, seller);
        assertThat(kept.getId()).isEqualTo(reportId);
        assertThat(kept.getCarId()).as("the car is gone").isNull();
        assertThat(kept.getCarTitle()).as("but it is still known which car it was").isEqualTo("2019 Audi A4");
        assertThat(kept.getReporterUsername()).as("the reporter is gone").isNull();

        assertThat(send(seller, DELETE, "/api/accounts/" + seller.accountId(), null)).isEqualTo(OK);
        assertThat(reportIds(admin, "ALL")).doesNotContain(reportId);
    }

    @Test
    void adminsCanRemoveAnyPhotoEvenTheLastOne(CapturedOutput output) {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000.00"));
        List<String> photos = uploadPhotos(seller, carId, PNG).getBody().getPhotoIds();
        String otherCarPhoto = rest.getForObject("/api/cars/" + createCar(seller, new BigDecimal("5000.00")),
                CarResponse.class).getPhotoIds().getFirst();
        User someone = signUp();
        String first = "/api/admin/cars/" + carId + "/photos/" + photos.get(0);

        assertThat(rest.exchange(first, DELETE, null, String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(send(someone, DELETE, first, null)).isEqualTo(FORBIDDEN);
        assertThat(send(admin, DELETE, "/api/admin/cars/" + carId + "/photos/" + otherCarPhoto, null))
                .as("another car's photo").isEqualTo(NOT_FOUND);

        assertThat(send(admin, DELETE, first, null)).isEqualTo(OK);
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).getPhotoIds()).containsExactly(photos.get(1));
        assertThat(rest.getForEntity("/api/photos/" + photos.get(0), String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(output).contains("admin " + admin.username() + " deleted photo " + photos.get(0) + " of car " + carId);

        assertThat(send(admin, DELETE, "/api/admin/cars/" + carId + "/photos/" + photos.get(1), null))
                .as("the last one too").isEqualTo(OK);
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).getPhotoIds()).isEmpty();
        assertThat(uploadPhotos(seller, carId, JPEG).getStatusCode()).as("the seller adds a new one").isEqualTo(OK);
    }

    private HttpStatusCode report(User user, Map<String, Object> body) {
        return send(user, POST, "/api/reports", body);
    }

    private Stats stats(User admin) {
        return as(admin).getForObject("/api/admin/stats", Stats.class);
    }

    private List<String> reportIds(User admin, String status) {
        return as(admin).getForObject("/api/admin/reports?size=50&status=" + status, ReportPage.class).items().stream()
                .map(AdminReportResponse::getId).toList();
    }

    private AdminReportResponse findReport(User admin, User reported) {
        return as(admin).getForObject("/api/admin/reports?size=50&status=ALL", ReportPage.class).items().stream()
                .filter(found -> reported.username().equals(found.getReportedUsername()))
                .findFirst().orElseThrow();
    }
}
