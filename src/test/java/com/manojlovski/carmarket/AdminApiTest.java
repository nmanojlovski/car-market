package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.dto.response.AdminAccountResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.enums.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@ExtendWith(OutputCaptureExtension.class)
class AdminApiTest extends IntegrationTest {

    // One page of GET /api/admin/accounts
    private record AccountPage(List<AdminAccountResponse> items, int page, int size, long totalItems, int totalPages) {
    }

    // GET /api/admin/stats
    private record Stats(long accounts, long sellers, long listings, long blockedAccounts) {
    }

    @Test
    void onlyAdminsCanUseTheAdminApi() {
        User alice = signUp();
        createCustomer(alice);
        String carId = createCar(alice, new BigDecimal("9000.00"));
        Map<String, HttpMethod> endpoints = Map.of(
                "/api/admin/accounts", GET,
                "/api/admin/accounts/" + alice.accountId() + "/block", PUT,
                "/api/admin/accounts/" + alice.accountId() + "/unblock", PUT,
                "/api/admin/cars", GET,
                "/api/admin/cars/" + carId, DELETE,
                "/api/admin/stats", GET);

        endpoints.forEach((url, method) -> {
            assertThat(rest.exchange(url, method, null, String.class).getStatusCode())
                    .as("a visitor: %s %s", method, url).isEqualTo(UNAUTHORIZED);
            assertThat(send(alice, method, url, null)).as("a normal user: %s %s", method, url).isEqualTo(FORBIDDEN);
        });
        assertThat(rest.getForEntity("/api/cars/" + carId, String.class).getStatusCode())
                .as("nothing was changed").isEqualTo(OK);
        assertThat(as(alice).getForObject("/api/accounts/me", AccountResponse.class).getRole()).isEqualTo(Role.USER);
    }

    @Test
    void adminsCanListAccountsAndCarsBlockUsersAndDeleteAnyCar(CapturedOutput output) {
        User admin = makeAdmin(signUp());
        assertThat(as(admin).getForObject("/api/accounts/me", AccountResponse.class).getRole()).isEqualTo(Role.ADMIN);
        User marko = signUp();
        String sellerId = createCustomer(marko);
        String garage = "garaza" + UUID.randomUUID().toString().substring(0, 8);
        assertThat(send(marko, PUT, "/api/customers/" + sellerId, customerBody(garage))).isEqualTo(OK);
        String carId = createCar(marko, new BigDecimal("9000.00"));
        String photoId = rest.getForObject("/api/cars/" + carId, CarResponse.class).getPhotoIds().getFirst();

        AdminAccountResponse row = onlyAccount(as(admin).getForObject("/api/admin/accounts?q=" + marko.username(), AccountPage.class));
        assertThat(row.getId()).isEqualTo(marko.accountId());
        assertThat(row.getEmail()).isEqualTo(marko.username() + "@example.com");
        assertThat(row.getRole()).isEqualTo(Role.USER);
        assertThat(row.isBlocked()).isFalse();
        assertThat(row.getCustomerId()).isEqualTo(sellerId);
        assertThat(row.getSellerName()).isEqualTo(garage);
        assertThat(row.getCarCount()).isEqualTo(1);
        assertThat(row.getCreatedAt()).isNotNull();
        assertThat(onlyAccount(as(admin).getForObject("/api/admin/accounts?q=" + garage.toUpperCase(), AccountPage.class))
                .getId()).as("found by seller name, in any case").isEqualTo(marko.accountId());
        AccountPage firstOne = as(admin).getForObject("/api/admin/accounts?size=1", AccountPage.class);
        assertThat(firstOne.items()).hasSize(1);
        assertThat(firstOne.totalItems()).isGreaterThanOrEqualTo(2);
        assertThat(firstOne.items().getFirst().getId()).as("newest first").isEqualTo(marko.accountId());
        assertThat(as(admin).getForObject("/api/admin/accounts?size=500", AccountPage.class).size()).isEqualTo(50);
        assertThat(send(admin, GET, "/api/admin/accounts?page=-1", null)).isEqualTo(BAD_REQUEST);

        CarPage cars = as(admin).getForObject("/api/admin/cars?q=" + garage, CarPage.class);
        assertThat(cars.items()).extracting(CarResponse::getId).containsExactly(carId);
        assertThat(cars.items().getFirst().getSellerName()).isEqualTo(garage);

        Stats before = as(admin).getForObject("/api/admin/stats", Stats.class);
        assertThat(before.accounts()).isGreaterThanOrEqualTo(2);
        assertThat(before.sellers()).isGreaterThanOrEqualTo(1);
        assertThat(before.listings()).isGreaterThanOrEqualTo(1);

        ResponseEntity<AdminAccountResponse> blocked = as(admin).exchange(
                "/api/admin/accounts/" + marko.accountId() + "/block", PUT, null, AdminAccountResponse.class);
        assertThat(blocked.getStatusCode()).isEqualTo(OK);
        assertThat(blocked.getBody().isBlocked()).isTrue();
        assertThat(as(admin).getForObject("/api/admin/stats", Stats.class).blockedAccounts())
                .isEqualTo(before.blockedAccounts() + 1);
        assertThat(output).contains("admin " + admin.username() + " blocked account " + marko.accountId()
                + " (" + marko.username() + ")");

        ResponseEntity<AdminAccountResponse> unblocked = as(admin).exchange(
                "/api/admin/accounts/" + marko.accountId() + "/unblock", PUT, null, AdminAccountResponse.class);
        assertThat(unblocked.getBody().isBlocked()).isFalse();
        assertThat(output).contains("admin " + admin.username() + " unblocked account " + marko.accountId());

        assertThat(send(admin, DELETE, "/api/admin/cars/" + carId, null)).as("someone else's car").isEqualTo(OK);
        assertThat(rest.getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(rest.getForEntity("/api/photos/" + photoId, String.class).getStatusCode())
                .as("its photos are deleted with it").isEqualTo(NOT_FOUND);
        assertThat(output).contains("admin " + admin.username() + " deleted car " + carId);
        assertThat(as(admin).getForObject("/api/admin/stats", Stats.class).listings()).isEqualTo(before.listings() - 1);
        assertThat(send(admin, DELETE, "/api/admin/cars/" + carId, null)).as("already gone").isEqualTo(NOT_FOUND);
    }

    @Test
    void blockedUsersCannotLogInUntilUnblocked() {
        User admin = makeAdmin(signUp());
        User marko = signUp();
        assertThat(logIn(marko.username(), PASSWORD).getStatusCode()).isEqualTo(OK);

        block(admin, marko);
        ResponseEntity<String> refused = logIn(marko.username(), PASSWORD);
        assertThat(refused.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(refused.getBody()).contains("This account has been blocked");
        assertThat(logIn(marko.username() + "@example.com", PASSWORD).getBody()).as("by email too")
                .contains("This account has been blocked");
        ResponseEntity<String> wrongPassword = logIn(marko.username(), "not-the-password");
        assertThat(wrongPassword.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(wrongPassword.getBody()).as("only someone with the password learns it's blocked")
                .doesNotContain("blocked");

        unblock(admin, marko);
        assertThat(logIn(marko.username(), PASSWORD).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void blockedSellersAreHiddenFromEveryoneButAdmins() {
        User admin = makeAdmin(signUp());
        User marko = signUp();
        String sellerId = createCustomer(marko);
        String carId = createCar(marko, new BigDecimal("9000.00"));
        User bob = signUp();
        String search = "/api/cars?sellerId=" + sellerId;
        assertThat(searchIds(search)).containsExactly(carId);

        block(admin, marko);
        assertThat(searchIds(search)).as("the search").isEmpty();
        assertThat(rest.getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(rest.getForEntity("/api/customers/" + sellerId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(as(bob).getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(as(bob).getForEntity("/api/customers/" + sellerId, String.class).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(Arrays.stream(as(bob).getForObject("/api/customers", CustomerResponse[].class)).map(CustomerResponse::getId))
                .doesNotContain(sellerId);

        assertThat(as(admin).getForObject(search, CarPage.class).items()).extracting(CarResponse::getId)
                .as("admins still see them").containsExactly(carId);
        assertThat(as(admin).getForEntity("/api/cars/" + carId, String.class).getStatusCode()).isEqualTo(OK);
        assertThat(as(admin).getForEntity("/api/customers/" + sellerId, String.class).getStatusCode()).isEqualTo(OK);
        assertThat(as(admin).getForObject("/api/admin/cars?size=50", CarPage.class).items())
                .filteredOn(car -> car.getId().equals(carId))
                .singleElement().as("marked as hidden for the admin list").matches(CarResponse::isSellerBlocked);

        unblock(admin, marko);
        assertThat(searchIds(search)).as("back after unblocking").containsExactly(carId);
        assertThat(as(admin).getForObject("/api/cars/" + carId, CarResponse.class).isSellerBlocked()).isFalse();
        assertThat(rest.getForEntity("/api/customers/" + sellerId, String.class).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void adminsCannotBeBlocked() {
        User admin = makeAdmin(signUp());
        User otherAdmin = makeAdmin(signUp());

        assertThat(send(admin, PUT, "/api/admin/accounts/" + admin.accountId() + "/block", null))
                .as("themselves").isEqualTo(CONFLICT);
        assertThat(send(admin, PUT, "/api/admin/accounts/" + otherAdmin.accountId() + "/block", null))
                .as("another admin").isEqualTo(CONFLICT);
        assertThat(logIn(admin.username(), PASSWORD).getStatusCode()).isEqualTo(OK);
        assertThat(logIn(otherAdmin.username(), PASSWORD).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void theRoleCannotBeSetThroughTheApi() {
        String username = "user-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> body = new HashMap<>(accountBody(username, username + "@example.com"));
        body.put("role", "ADMIN");

        ResponseEntity<AccountResponse> created = rest.postForEntity("/api/accounts", body, AccountResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(CREATED);
        assertThat(created.getBody().getRole()).as("signing up").isEqualTo(Role.USER);
        User user = new User(username, created.getBody().getId());

        assertThat(send(user, PUT, "/api/accounts/" + user.accountId(), body)).isEqualTo(OK);
        assertThat(as(user).getForObject("/api/accounts/me", AccountResponse.class).getRole())
                .as("updating the account").isEqualTo(Role.USER);
        assertThat(accountRepository.findById(user.accountId()).orElseThrow().getRole()).isEqualTo(Role.USER);
        assertThat(send(user, GET, "/api/admin/stats", null)).isEqualTo(FORBIDDEN);
    }

    // Stands in for the UPDATE in the README: no API can make someone an admin
    private User makeAdmin(User user) {
        Account account = accountRepository.findById(user.accountId()).orElseThrow();
        account.setRole(Role.ADMIN);
        accountRepository.save(account);
        return user;
    }

    private void block(User admin, User user) {
        assertThat(send(admin, PUT, "/api/admin/accounts/" + user.accountId() + "/block", null)).isEqualTo(OK);
    }

    private void unblock(User admin, User user) {
        assertThat(send(admin, PUT, "/api/admin/accounts/" + user.accountId() + "/unblock", null)).isEqualTo(OK);
    }

    // Logging in the way the web page does: /api/accounts/me with HTTP Basic, marked as coming from the page
    private ResponseEntity<String> logIn(String login, String password) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Requested-With", "XMLHttpRequest");
        headers.setBasicAuth(login, password);
        return rest.exchange("/api/accounts/me", GET, new HttpEntity<>(headers), String.class);
    }

    private static AdminAccountResponse onlyAccount(AccountPage page) {
        assertThat(page.items()).hasSize(1);
        assertThat(page.totalItems()).isEqualTo(1);
        return page.items().getFirst();
    }
}
