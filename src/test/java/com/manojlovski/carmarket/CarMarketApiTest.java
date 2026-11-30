package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.model.enums.Currency;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

class CarMarketApiTest extends IntegrationTest {

    private static final String PASSWORD = "correct-horse";

    private record User(String username, String accountId) {
    }

    @Test
    void anonymousUsersCanOnlySignUp() {
        assertThat(rest.getForEntity("/api/cars", String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(signUp().accountId()).isNotBlank();
    }

    @Test
    void theWebPageLoadsWithoutLoggingIn() {
        ResponseEntity<String> page = rest.getForEntity("/", String.class);

        assertThat(page.getStatusCode()).isEqualTo(OK);
        assertThat(page.getBody()).contains("<title>Car Market</title>", "<div id=\"root\">");

        // The React build gives its script and stylesheet hashed names, so read them from the page
        Matcher assets = Pattern.compile("(?:src|href)=\"(/assets/[^\"]+)\"").matcher(page.getBody());
        int assetCount = 0;
        while (assets.find()) {
            assertThat(rest.getForEntity(assets.group(1), String.class).getStatusCode()).isEqualTo(OK);
            assetCount++;
        }
        assertThat(assetCount).as("script and stylesheet linked from the page").isGreaterThanOrEqualTo(2);
        assertThat(rest.getForEntity("/favicon.svg", String.class).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void failedLoginFromThePageDoesNotTriggerTheBrowserLoginPopup() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Requested-With", "XMLHttpRequest");
        headers.setBasicAuth("nobody", "wrong-password");

        ResponseEntity<String> response = rest.exchange("/api/accounts/me", HttpMethod.GET,
                new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getHeaders().containsKey(HttpHeaders.WWW_AUTHENTICATE)).isFalse();
    }

    @Test
    void invalidSignUpReturns400NotUnauthorized() {
        ResponseEntity<String> response = rest.postForEntity("/api/accounts",
                accountBody("", "not-an-email"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
    }

    @Test
    void duplicateUsernameOrEmailReturns409() {
        User alice = signUp();

        assertThat(rest.postForEntity("/api/accounts",
                accountBody(alice.username(), "new-" + alice.username() + "@example.com"), String.class)
                .getStatusCode()).isEqualTo(CONFLICT);
        assertThat(rest.postForEntity("/api/accounts",
                accountBody("new-" + alice.username(), alice.username() + "@example.com"), String.class)
                .getStatusCode()).isEqualTo(CONFLICT);
    }

    @Test
    void usersCanOnlySeeAndChangeTheirOwnAccount() {
        User alice = signUp();
        User bob = signUp();
        String aliceUrl = "/api/accounts/" + alice.accountId();

        assertThat(as(bob).getForEntity(aliceUrl, String.class).getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(send(bob, PUT, aliceUrl, accountBody(bob.username(), bob.username() + "@example.com")))
                .isEqualTo(FORBIDDEN);
        assertThat(send(bob, DELETE, aliceUrl, null)).isEqualTo(FORBIDDEN);

        AccountResponse me = as(alice).getForObject("/api/accounts/me", AccountResponse.class);
        assertThat(me.getId()).isEqualTo(alice.accountId());
        assertThat(me.getUsername()).isEqualTo(alice.username());
    }

    @Test
    void onlyTheSellerCanChangeOrDeleteACar() {
        User alice = signUp();
        createCustomer(alice);
        User bob = signUp();
        createCustomer(bob);
        String carUrl = "/api/cars/" + createCar(alice, new BigDecimal("15000.00"));

        assertThat(send(bob, PUT, carUrl, carBody("Hacked", new BigDecimal("1.00")))).isEqualTo(FORBIDDEN);
        assertThat(send(bob, DELETE, carUrl, null)).isEqualTo(FORBIDDEN);

        assertThat(send(alice, PUT, carUrl, carBody("BMW", new BigDecimal("14500.00")))).isEqualTo(OK);
        assertThat(as(bob).getForObject(carUrl, CarResponse.class).getBrand()).isEqualTo("BMW");
        assertThat(send(alice, DELETE, carUrl, null)).isEqualTo(OK);
        assertThat(as(alice).getForEntity(carUrl, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
    }

    @Test
    void onlyTheOwnerCanChangeOrDeleteACustomerProfile() {
        User alice = signUp();
        String customerUrl = "/api/customers/" + createCustomer(alice);
        User bob = signUp();
        createCustomer(bob);

        assertThat(send(bob, PUT, customerUrl, customerBody("Taken over"))).isEqualTo(FORBIDDEN);
        assertThat(send(bob, DELETE, customerUrl, null)).isEqualTo(FORBIDDEN);

        assertThat(send(alice, PUT, customerUrl, customerBody("Alice Cars"))).isEqualTo(OK);
        assertThat(as(bob).getForObject(customerUrl, CustomerResponse.class).getName()).isEqualTo("Alice Cars");
    }

    @Test
    void listingACarNeedsACustomerProfileFirst() {
        User alice = signUp();

        assertThat(send(alice, POST, "/api/cars", carBody("Audi", new BigDecimal("9000.00")))).isEqualTo(CONFLICT);
    }

    @Test
    void customerProfileWithoutAddressOrPhoneIsAccepted() {
        User alice = signUp();

        assertThat(send(alice, POST, "/api/customers", Map.of("name", "Alice", "sellerType", "COMPANY")))
                .isEqualTo(CREATED);
    }

    @Test
    void carsWithMissingOrInvalidFieldsAreRejected() {
        User alice = signUp();
        createCustomer(alice);

        assertThat(send(alice, POST, "/api/cars", Map.of("brand", "Audi", "model", "A4", "color", "Black")))
                .isEqualTo(BAD_REQUEST);
        assertThat(send(alice, POST, "/api/cars", carBody("A".repeat(21), new BigDecimal("9000.00"))))
                .isEqualTo(BAD_REQUEST);
        assertThat(send(alice, POST, "/api/cars", carBody("Audi", new BigDecimal("-5.00"))))
                .isEqualTo(BAD_REQUEST);

        Map<String, Object> noCurrency = new HashMap<>(carBody("Audi", new BigDecimal("9000.00")));
        noCurrency.remove("currency");
        assertThat(send(alice, POST, "/api/cars", noCurrency)).isEqualTo(BAD_REQUEST);

        Map<String, Object> unknownCurrency = new HashMap<>(carBody("Audi", new BigDecimal("9000.00")));
        unknownCurrency.put("currency", "USD");
        assertThat(send(alice, POST, "/api/cars", unknownCurrency)).isEqualTo(BAD_REQUEST);
    }

    @Test
    void priceKeepsItsCents() {
        User alice = signUp();
        createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("1234567.89"));

        CarResponse car = as(alice).getForObject("/api/cars/" + carId, CarResponse.class);

        assertThat(car.getPrice()).isEqualByComparingTo("1234567.89");
        assertThat(car.getCurrency()).isEqualTo(Currency.EUR);
    }

    @Test
    void carsCanBePricedInDenars() {
        User alice = signUp();
        createCustomer(alice);
        Map<String, Object> body = new HashMap<>(carBody("Opel", new BigDecimal("615000")));
        body.put("currency", "MKD");

        ResponseEntity<CarResponse> created = as(alice).postForEntity("/api/cars", body, CarResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(CREATED);
        String carUrl = "/api/cars/" + created.getBody().getId();

        CarResponse car = as(alice).getForObject(carUrl, CarResponse.class);
        assertThat(car.getCurrency()).isEqualTo(Currency.MKD);
        assertThat(car.getPrice()).isEqualByComparingTo("615000");

        assertThat(send(alice, PUT, carUrl, carBody("Opel", new BigDecimal("10000")))).isEqualTo(OK);
        assertThat(as(alice).getForObject(carUrl, CarResponse.class).getCurrency()).isEqualTo(Currency.EUR);
    }

    @Test
    void deletingACustomerProfileDeletesItsCarsButKeepsTheAccount() {
        User alice = signUp();
        String customerId = createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("9999.99"));

        assertThat(send(alice, DELETE, "/api/customers/" + customerId, null)).isEqualTo(OK);

        assertThat(as(alice).getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(as(alice).getForEntity("/api/cars", String.class).getStatusCode()).isEqualTo(OK);
        assertThat(as(alice).getForObject("/api/accounts/me", AccountResponse.class).getCustomerId()).isNull();
        createCustomer(alice);
    }

    @Test
    void deletingAnAccountDeletesItsProfileAndCars() {
        User alice = signUp();
        String customerId = createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("9999.99"));
        User bob = signUp();

        assertThat(send(alice, DELETE, "/api/accounts/" + alice.accountId(), null)).isEqualTo(OK);

        assertThat(as(bob).getForEntity("/api/customers/" + customerId, String.class).getStatusCode())
                .isEqualTo(NOT_FOUND);
        assertThat(as(bob).getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(as(alice).getForEntity("/api/accounts/me", String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
    }

    private User signUp() {
        String username = "user-" + UUID.randomUUID().toString().substring(0, 8);
        ResponseEntity<AccountResponse> response = rest.postForEntity("/api/accounts",
                accountBody(username, username + "@example.com"), AccountResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return new User(username, response.getBody().getId());
    }

    private String createCustomer(User user) {
        ResponseEntity<CustomerResponse> response = as(user).postForEntity("/api/customers",
                customerBody("Seller " + user.username()), CustomerResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return response.getBody().getId();
    }

    private String createCar(User user, BigDecimal price) {
        ResponseEntity<CarResponse> response = as(user).postForEntity("/api/cars",
                carBody("Audi", price), CarResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return response.getBody().getId();
    }

    private HttpStatusCode send(User user, HttpMethod method, String url, Object body) {
        return as(user).exchange(url, method, new HttpEntity<>(body), String.class).getStatusCode();
    }

    private TestRestTemplate as(User user) {
        return rest.withBasicAuth(user.username(), PASSWORD);
    }

    private static Map<String, Object> accountBody(String username, String email) {
        return Map.of("username", username, "email", email, "password", PASSWORD);
    }

    private static Map<String, Object> customerBody(String name) {
        return Map.of("name", name, "sellerType", "INDIVIDUAL");
    }

    private static Map<String, Object> carBody(String brand, BigDecimal price) {
        return Map.of("brand", brand, "model", "A4", "color", "Black", "year", 2019, "price", price, "currency", "EUR");
    }
}
