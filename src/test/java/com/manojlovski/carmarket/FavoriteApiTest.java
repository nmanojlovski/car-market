package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

class FavoriteApiTest extends IntegrationTest {

    @Test
    void savedCarsAreListedNewestFirstAndCanBeRemoved() {
        User seller = signUp();
        createCustomer(seller);
        String first = createCar(seller, new BigDecimal("1000.00"));
        String second = createCar(seller, new BigDecimal("2000.00"));
        User buyer = signUp();

        assertThat(send(buyer, PUT, "/api/favorites/" + first, null)).isEqualTo(NO_CONTENT);
        assertThat(send(buyer, PUT, "/api/favorites/" + second, null)).isEqualTo(NO_CONTENT);
        // Saving a car again changes nothing
        assertThat(send(buyer, PUT, "/api/favorites/" + first, null)).isEqualTo(NO_CONTENT);

        assertThat(ids(buyer)).containsExactlyInAnyOrder(first, second);
        CarPage page = as(buyer).getForObject("/api/favorites", CarPage.class);
        assertThat(page.items()).extracting(CarResponse::getId).containsExactly(second, first);
        assertThat(page.totalItems()).isEqualTo(2);
        assertThat(page.items().getFirst().getPhotoIds()).as("shown like any car in a list").hasSize(1);

        assertThat(send(buyer, DELETE, "/api/favorites/" + first, null)).isEqualTo(NO_CONTENT);
        // Taking off a car that isn't saved is fine too
        assertThat(send(buyer, DELETE, "/api/favorites/" + first, null)).isEqualTo(NO_CONTENT);
        assertThat(ids(buyer)).containsExactly(second);
        assertThat(as(buyer).getForObject("/api/favorites", CarPage.class).items())
                .extracting(CarResponse::getId).containsExactly(second);
    }

    @Test
    void everyoneHasTheirOwnListAndItNeedsALogin() {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("1000.00"));
        User ana = signUp();
        User bob = signUp();

        assertThat(send(ana, PUT, "/api/favorites/" + carId, null)).isEqualTo(NO_CONTENT);

        assertThat(ids(ana)).containsExactly(carId);
        assertThat(ids(bob)).isEmpty();
        assertThat(as(bob).getForObject("/api/favorites", CarPage.class).items()).isEmpty();
        for (String url : List.of("/api/favorites", "/api/favorites/ids")) {
            assertThat(rest.getForEntity(url, String.class).getStatusCode()).as(url).isEqualTo(UNAUTHORIZED);
        }
        assertThat(rest.exchange("/api/favorites/" + carId, PUT, null, String.class).getStatusCode())
                .isEqualTo(UNAUTHORIZED);
        assertThat(rest.exchange("/api/favorites/" + carId, DELETE, null, String.class).getStatusCode())
                .isEqualTo(UNAUTHORIZED);
    }

    @Test
    void aCarThatDoesNotExistCannotBeSaved() {
        User buyer = signUp();

        assertThat(send(buyer, PUT, "/api/favorites/no-such-car", null)).isEqualTo(NOT_FOUND);
        assertThat(ids(buyer)).isEmpty();
    }

    @Test
    void aDeletedCarLeavesTheListAndABlockedSellersCarsAreHiddenUntilUnblocked() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        createCustomer(seller);
        String gone = createCar(seller, new BigDecimal("1000.00"));
        String kept = createCar(seller, new BigDecimal("2000.00"));
        User buyer = signUp();
        send(buyer, PUT, "/api/favorites/" + gone, null);
        send(buyer, PUT, "/api/favorites/" + kept, null);

        assertThat(send(seller, DELETE, "/api/cars/" + gone, null)).isEqualTo(OK);
        assertThat(ids(buyer)).containsExactly(kept);

        assertThat(send(admin, PUT, "/api/admin/accounts/" + seller.accountId() + "/block", null)).isEqualTo(OK);
        assertThat(as(buyer).getForObject("/api/favorites", CarPage.class).items()).isEmpty();
        assertThat(as(buyer).getForObject("/api/favorites", CarPage.class).totalItems()).isZero();
        assertThat(send(buyer, PUT, "/api/favorites/" + kept, null)).as("saving a hidden car").isEqualTo(NOT_FOUND);

        assertThat(send(admin, PUT, "/api/admin/accounts/" + seller.accountId() + "/unblock", null)).isEqualTo(OK);
        assertThat(as(buyer).getForObject("/api/favorites", CarPage.class).items())
                .extracting(CarResponse::getId).containsExactly(kept);
    }

    @Test
    void theListIsPagedAndAPagePastTheEndIsEmpty() {
        User seller = signUp();
        createCustomer(seller);
        User buyer = signUp();
        for (int i = 0; i < 21; i++) {
            send(buyer, PUT, "/api/favorites/" + createCar(seller, new BigDecimal("1000.00")), null);
        }

        CarPage first = as(buyer).getForObject("/api/favorites", CarPage.class);
        assertThat(first.items()).hasSize(20);
        assertThat(first.totalItems()).isEqualTo(21);
        assertThat(first.totalPages()).isEqualTo(2);
        assertThat(as(buyer).getForObject("/api/favorites?page=1", CarPage.class).items()).hasSize(1);
        assertThat(as(buyer).getForObject("/api/favorites?page=5", CarPage.class).items()).isEmpty();
        assertThat(as(buyer).getForObject("/api/favorites?page=-3", CarPage.class).items()).hasSize(20);
    }

    private List<String> ids(User user) {
        return Arrays.asList(as(user).getForObject("/api/favorites/ids", String[].class));
    }
}
