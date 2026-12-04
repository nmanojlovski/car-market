package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;

// Listings an admin highlights (an orange card) or sponsors (moved up in the search, marked as sponsored)
class PromotedCarsApiTest extends IntegrationTest {

    @Test
    void onlyAdminsHighlightOrSponsorAndTheSellersChangesKeepIt() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000"));
        String url = "/api/admin/cars/" + carId + "/promotion";

        assertThat(send(seller, PUT, url, Map.of("sponsored", true))).isEqualTo(FORBIDDEN);
        assertThat(send(admin, PUT, "/api/admin/cars/no-such-car/promotion", Map.of("sponsored", true))).isEqualTo(NOT_FOUND);

        CarResponse highlighted = promote(admin, carId, Map.of("highlighted", true));
        assertThat(highlighted.isHighlighted()).isTrue();
        assertThat(highlighted.isSponsored()).isFalse();
        CarResponse both = promote(admin, carId, Map.of("sponsored", true));
        assertThat(both.isHighlighted()).as("left out, so kept").isTrue();
        assertThat(both.isSponsored()).isTrue();

        assertThat(send(seller, PUT, "/api/cars/" + carId, carBody("Audi", new BigDecimal("8500")))).isEqualTo(OK);
        CarResponse afterEdit = rest.getForObject("/api/cars/" + carId, CarResponse.class);
        assertThat(afterEdit.isHighlighted()).isTrue();
        assertThat(afterEdit.isSponsored()).isTrue();

        assertThat(promote(admin, carId, Map.of("highlighted", false, "sponsored", false)).isSponsored()).isFalse();
    }

    @Test
    void sponsoredCarsTakeTheFirstThreePlacesFiveOfTheFirstTenAndSevenOfTheFirstTwenty() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        String sellerId = createCustomer(seller);
        String word = "promo" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 25; i++) {
            createCar(seller, described(word));
        }
        // Newest first, before anything is sponsored
        List<String> order = searchIds("/api/cars?size=50&q=" + word);
        assertThat(order).hasSize(25);
        // The 8 oldest are sponsored, and so is a car that doesn't match the search
        for (String carId : order.subList(17, 25)) {
            promote(admin, carId, Map.of("sponsored", true));
        }
        promote(admin, createCar(seller, new BigDecimal("1000")), Map.of("sponsored", true));

        // order.get(17) is the 18th car: places 1, 2, 3, 6, 9, 14 and 18 go to the 18th to 24th cars in turn,
        // and the 25th, also sponsored, keeps its place at the end
        List<String> expected = Stream.of(18, 19, 20, 1, 2, 21, 3, 4, 22, 5, 6, 7, 8, 23, 9, 10, 11, 24, 12, 13,
                14, 15, 16, 17, 25).map(place -> order.get(place - 1)).toList();
        assertThat(searchIds("/api/cars?size=50&q=" + word)).isEqualTo(expected);
        // Page by page, nothing is shown twice or left out
        for (int size : List.of(20, 7)) {
            List<String> pages = new ArrayList<>();
            for (int page = 0; page * size < 25; page++) {
                pages.addAll(searchIds("/api/cars?q=" + word + "&size=" + size + "&page=" + page));
            }
            assertThat(pages).as("pages of " + size).isEqualTo(expected);
        }
        // Whatever the order chosen
        assertThat(searchIds("/api/cars?sort=price-desc&q=" + word).subList(0, 3))
                .allMatch(order.subList(17, 25)::contains);

        // A seller's own page and the admin list keep the plain order
        assertThat(searchIds("/api/cars?size=50&sellerId=" + sellerId).subList(1, 26)).isEqualTo(order);
        assertThat(as(admin).getForObject("/api/admin/cars?size=50&q=" + word, CarPage.class).items().stream()
                .map(CarResponse::getId).toList()).isEqualTo(order);
    }

    @Test
    void carsCanBeSearchedByColor() {
        User seller = signUp();
        createCustomer(seller);
        String word = "color" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> grey = new HashMap<>(described(word));
        grey.put("color", "Grey");
        String greyId = createCar(seller, grey);
        createCar(seller, described(word));

        assertThat(searchIds("/api/cars?color=grey&q=" + word)).containsExactly(greyId);
    }

    private CarResponse promote(User admin, String carId, Map<String, Object> body) {
        ResponseEntity<CarResponse> response = as(admin).exchange("/api/admin/cars/" + carId + "/promotion", PUT,
                new HttpEntity<>(body), CarResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(OK);
        return response.getBody();
    }

    private static Map<String, Object> described(String word) {
        Map<String, Object> body = new HashMap<>(carBody("Audi", new BigDecimal("9000")));
        body.put("description", "Listed for the test " + word);
        return body;
    }
}
