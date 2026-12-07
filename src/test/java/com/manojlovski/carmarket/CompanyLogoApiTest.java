package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.FOUND;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE;

// A company's logo, shown beside its name
class CompanyLogoApiTest extends IntegrationTest {

    @Test
    void aCompanyAddsReplacesAndRemovesItsLogo() {
        User company = signUp();
        String id = createCompany(company);
        String url = logoPath(id);
        assertThat(rest.getForEntity(url, byte[].class).getStatusCode()).isEqualTo(NOT_FOUND);

        String logoUrl = uploadLogo(company, id, PNG).getLogoUrl();
        assertThat(logoUrl).startsWith("/images/logos/" + id + "/").endsWith(".png");
        // Anyone may see it, and it may be kept for good: a new logo gets a new address
        ResponseEntity<byte[]> logo = image(logoUrl);
        assertThat(logo.getStatusCode()).isEqualTo(OK);
        assertThat(logo.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(logo.getBody()).isEqualTo(PNG);
        assertThat(logo.getHeaders().getCacheControl()).contains("immutable");
        // The address the logo used to have sends the browser on to the current one, and isn't kept
        ResponseEntity<String> old = noRedirects().getForEntity(url, String.class);
        assertThat(old.getStatusCode()).isEqualTo(FOUND);
        assertThat(old.getHeaders().getLocation()).hasToString(logoUrl);
        assertThat(old.getHeaders().getCacheControl()).isEqualTo("no-cache");

        // The profile and the company's cars carry the address
        String carId = createCar(company, new BigDecimal("12000"));
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).getSellerLogoUrl()).isEqualTo(logoUrl);
        assertThat(rest.getForObject("/api/customers/" + id, CustomerResponse.class).getLogoUrl()).isEqualTo(logoUrl);

        // A new logo gets a new address, and the old file goes
        String newUrl = uploadLogo(company, id, WEBP).getLogoUrl();
        assertThat(newUrl).isNotEqualTo(logoUrl).endsWith(".webp");
        assertThat(image(newUrl).getBody()).isEqualTo(WEBP);
        assertThat(stored(logoUrl)).isFalse();

        ResponseEntity<CustomerResponse> removed = as(company).exchange(url, DELETE, null, CustomerResponse.class);
        assertThat(removed.getStatusCode()).isEqualTo(OK);
        assertThat(removed.getBody().getLogoUrl()).isNull();
        assertThat(stored(newUrl)).isFalse();
        assertThat(rest.getForEntity(url, byte[].class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).getSellerLogoUrl()).isNull();
    }

    @Test
    void onlyTheCompanyItselfAddsALogoAndOnlyAnImage() {
        User company = signUp();
        String id = createCompany(company);
        User individual = signUp();
        String individualId = createCustomer(individual);

        assertThat(uploadStatus(as(individual), individualId, PNG)).isEqualTo(CONFLICT);
        assertThat(uploadStatus(as(individual), id, PNG)).isEqualTo(FORBIDDEN);
        assertThat(uploadStatus(rest, id, PNG)).isEqualTo(UNAUTHORIZED);
        assertThat(send(individual, DELETE, logoPath(id), null)).isEqualTo(FORBIDDEN);

        assertThat(uploadStatus(as(company), id, "not an image".getBytes())).isEqualTo(UNSUPPORTED_MEDIA_TYPE);
        byte[] tooBig = Arrays.copyOf(PNG, 2 * 1024 * 1024 + 1);
        assertThat(uploadStatus(as(company), id, tooBig)).isEqualTo(PAYLOAD_TOO_LARGE);
        assertThat(rest.getForObject("/api/customers/" + id, CustomerResponse.class).getLogoUrl()).isNull();
    }

    @Test
    void aSellerThatStopsBeingACompanyLosesItsLogo() {
        User company = signUp();
        String id = createCompany(company);
        uploadLogo(company, id, JPEG);

        assertThat(send(company, PUT, "/api/customers/" + id, Map.of("name", "Now private", "sellerType", "INDIVIDUAL")))
                .isEqualTo(OK);
        assertThat(rest.getForObject("/api/customers/" + id, CustomerResponse.class).getLogoUrl()).isNull();
        assertThat(rest.getForEntity(logoPath(id), byte[].class).getStatusCode()).isEqualTo(NOT_FOUND);

        // Becoming a company again doesn't bring the old logo back
        assertThat(send(company, PUT, "/api/customers/" + id, Map.of("name", "A company again", "sellerType", "COMPANY")))
                .isEqualTo(OK);
        assertThat(rest.getForObject("/api/customers/" + id, CustomerResponse.class).getLogoUrl()).isNull();
    }

    @Test
    void aBlockedSellersLogoIsHiddenExceptFromAdmins() {
        User admin = makeAdmin(signUp());
        User company = signUp();
        String id = createCompany(company);
        uploadLogo(company, id, PNG);

        assertThat(send(admin, PUT, "/api/admin/accounts/" + company.accountId() + "/block", null)).isEqualTo(OK);
        assertThat(noRedirects().getForEntity(logoPath(id), String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(noRedirects().withBasicAuth(admin.username(), PASSWORD).getForEntity(logoPath(id), String.class)
                .getStatusCode()).isEqualTo(FOUND);
    }

    private String createCompany(User user) {
        ResponseEntity<CustomerResponse> response = as(user).postForEntity("/api/customers",
                Map.of("name", "Company " + user.username(), "sellerType", "COMPANY"), CustomerResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return response.getBody().getId();
    }

    private CustomerResponse uploadLogo(User user, String customerId, byte[] image) {
        ResponseEntity<CustomerResponse> response = as(user).exchange(logoPath(customerId), PUT, logoForm(image),
                CustomerResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(OK);
        return response.getBody();
    }

    private static HttpStatusCode uploadStatus(TestRestTemplate template, String customerId, byte[] image) {
        return template.exchange(logoPath(customerId), PUT, logoForm(image), String.class).getStatusCode();
    }

    // As the web page sends it: one part named "file"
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

    private static String logoPath(String customerId) {
        return "/api/customers/" + customerId + "/logo";
    }
}
