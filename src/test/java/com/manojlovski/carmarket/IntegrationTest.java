package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.enums.Role;
import com.manojlovski.carmarket.repository.AccountRepository;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.CREATED;

/**
 * Runs the whole app over real HTTP against a throwaway PostgreSQL started in-process,
 * so the tests need neither Docker nor a local database. Also holds the helpers the API tests share:
 * signing up, creating seller profiles and cars, and sending requests as a given user.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
// Every test request comes from 127.0.0.1, so the real limits per address would stop the tests after a few
// sign-ups. LoginProtectionApiTest checks the limits with their real values.
@TestPropertySource(properties = {
        "app.limits.login-failures-per-account=1000000",
        "app.limits.login-failures-per-ip=1000000",
        "app.limits.signups-per-ip-per-hour=1000000",
        "app.limits.forgot-passwords-per-ip-per-hour=1000000"})
public abstract class IntegrationTest {

    private static final EmbeddedPostgres POSTGRES = startPostgres();

    @Autowired
    protected TestRestTemplate rest;

    // Follows the password rules: 15+ characters, an uppercase and a lowercase letter and a digit
    protected static final String PASSWORD = "Correct-horse-2026";

    protected record User(String username, String accountId) {
    }

    // One page of GET /api/cars
    protected record CarPage(List<CarResponse> items, int page, int size, long totalItems, int totalPages) {
    }

    @Autowired
    protected AccountRepository accountRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    // The first bytes of a JPEG and a PNG file, which is all the server checks
    protected static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F'};
    protected static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 13};
    protected static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    // Photos and logos go to a throwaway folder (LocalImageStorage), as they would locally without R2
    protected static final Path IMAGES = createImagesFolder();

    @DynamicPropertySource
    static void useEmbeddedPostgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
        registry.add("app.images.folder", IMAGES::toString);
    }

    private static Path createImagesFolder() {
        try {
            return Files.createTempDirectory("car-market-images");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static EmbeddedPostgres startPostgres() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // A priority car shows in every search, even ones it doesn't match (see PriorityPlacement), and all the tests
    // share one database: so no test leaves one behind for the next
    @AfterEach
    void noPriorityCarsLeft() {
        jdbcTemplate.update("UPDATE car SET sponsored = false, sponsored_until = NULL WHERE sponsored");
    }

    // ---------- Helpers shared by the API tests ----------

    // Stands in for the UPDATE in the README: no API can make someone an admin
    protected User makeAdmin(User user) {
        Account account = accountRepository.findById(user.accountId()).orElseThrow();
        account.setRole(Role.ADMIN);
        accountRepository.save(account);
        return user;
    }

    // A new account with its email confirmed, as most tests need (selling and reporting require it)
    protected User signUp() {
        User user = signUpUnverified();
        Account account = accountRepository.findById(user.accountId()).orElseThrow();
        account.setEmailVerified(true);
        accountRepository.save(account);
        return user;
    }

    // A new account as signing up leaves it: logged in, but its email not confirmed yet
    protected User signUpUnverified() {
        String username = "user-" + UUID.randomUUID().toString().substring(0, 8);
        ResponseEntity<AccountResponse> response = rest.postForEntity("/api/accounts",
                accountBody(username, username + "@example.com"), AccountResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return new User(username, response.getBody().getId());
    }

    protected String createCustomer(User user) {
        ResponseEntity<CustomerResponse> response = as(user).postForEntity("/api/customers",
                customerBody("Seller " + user.username()), CustomerResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return response.getBody().getId();
    }

    protected String createCar(User user, BigDecimal price) {
        return createCar(user, carBody("Audi", price));
    }

    // Lists a car with one photo and returns its id
    protected String createCar(User user, Map<String, Object> body) {
        ResponseEntity<CarResponse> response = as(user).postForEntity("/api/cars", carForm(body, JPEG), CarResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return response.getBody().getId();
    }

    protected HttpStatusCode postCar(User user, Map<String, Object> body, byte[]... images) {
        return as(user).postForEntity("/api/cars", carForm(body, images), String.class).getStatusCode();
    }

    protected HttpStatusCode putCar(User user, String carUrl, Map<String, Object> body, List<String> removePhotoIds,
                                  byte[]... images) {
        HttpEntity<MultiValueMap<String, Object>> form = carForm(body, images);
        removePhotoIds.forEach(photoId -> form.getBody().add("removePhotoIds", photoId));
        return as(user).exchange(carUrl, PUT, form, String.class).getStatusCode();
    }

    // The car's details as JSON in the part "car" and its photos in parts named "files", as the web page sends them
    protected static HttpEntity<MultiValueMap<String, Object>> carForm(Map<String, Object> car, byte[]... images) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        HttpHeaders jsonPart = new HttpHeaders();
        jsonPart.setContentType(MediaType.APPLICATION_JSON);
        body.add("car", new HttpEntity<>(car, jsonPart));
        addFiles(body, images);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return new HttpEntity<>(body, headers);
    }

    protected HttpStatusCode send(User user, HttpMethod method, String url, Object body) {
        return as(user).exchange(url, method, new HttpEntity<>(body), String.class).getStatusCode();
    }

    protected TestRestTemplate as(User user) {
        return rest.withBasicAuth(user.username(), PASSWORD);
    }

    // For signing up, and for changing the account (which needs the current password, the same one here)
    protected static Map<String, Object> accountBody(String username, String email) {
        return Map.of("username", username, "email", email, "password", PASSWORD, "currentPassword", PASSWORD,
                "termsAccepted", true);
    }

    protected static Map<String, Object> customerBody(String name) {
        return Map.of("name", name, "sellerType", "INDIVIDUAL");
    }

    protected static Map<String, Object> carBody(String brand, BigDecimal price) {
        return Map.of("brand", brand, "model", "A4", "color", "Black", "year", 2019, "price", price, "currency", "EUR",
                "mileage", 120_000, "fuelType", "DIESEL", "transmission", "MANUAL", "municipality", "CENTAR");
    }

    protected static Map<String, Object> searchCar(String brand, String model, int year, String price, String currency,
                                                 int mileage, String fuelType, String transmission, String description,
                                                 String municipality) {
        Map<String, Object> body = new HashMap<>(Map.of("brand", brand, "model", model, "color", "Blue", "year", year,
                "price", new BigDecimal(price), "currency", currency, "mileage", mileage, "fuelType", fuelType,
                "transmission", transmission, "municipality", municipality));
        body.put("description", description);
        return body;
    }

    // The ids of the cars a visitor (not logged in) finds at this address, in the order returned
    protected List<String> searchIds(String url) {
        return rest.getForObject(url, CarPage.class).items().stream().map(CarResponse::getId).toList();
    }

    // An account as it could be made before usernames had to be free of "@", straight in the database
    protected Account saveOldAccount(String username, String email) {
        Account account = new Account();
        account.setUsername(username);
        account.setEmail(email);
        account.setPassword(passwordEncoder.encode(PASSWORD));
        // Accounts from before email confirmation count as confirmed (migration V10)
        account.setEmailVerified(true);
        return accountRepository.save(account);
    }

    // A stored image as a visitor's browser would load it, from the address the API gave for it
    protected ResponseEntity<byte[]> image(String url) {
        return rest.getForEntity(url, byte[].class);
    }

    // For checking where an address sends the browser, rather than following it
    protected TestRestTemplate noRedirects() {
        return rest.withRequestFactorySettings(settings -> settings.withRedirects(ClientHttpRequestFactorySettings.Redirects.DONT_FOLLOW));
    }

    // Whether a stored image's file is still there
    protected static boolean stored(String url) {
        return Files.exists(IMAGES.resolve(url.substring("/images/".length())));
    }

    protected ResponseEntity<CarResponse> uploadPhotos(User user, String carId, byte[]... images) {
        return postPhotos(as(user), carId, images);
    }

    protected static ResponseEntity<CarResponse> postPhotos(TestRestTemplate template, String carId, byte[]... images) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        addFiles(body, images);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return template.postForEntity("/api/cars/" + carId + "/photos", new HttpEntity<>(body, headers), CarResponse.class);
    }

    protected static void addFiles(MultiValueMap<String, Object> body, byte[]... images) {
        for (int i = 0; i < images.length; i++) {
            String filename = "photo-" + i;
            body.add("files", new ByteArrayResource(images[i]) {
                @Override
                public String getFilename() {
                    return filename;
                }
            });
        }
    }
}
