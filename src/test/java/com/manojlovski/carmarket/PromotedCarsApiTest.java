package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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
    void priorityCarsTakeTheFirstOfEveryTenPlacesMatchingOnesFirst() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        String sellerId = createCustomer(seller);
        String word = "promo" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 25; i++) {
            createCar(seller, described(word));
        }
        // Newest first, before anything is priority
        List<String> order = searchIds("/api/cars?size=50&q=" + word);
        assertThat(order).hasSize(25);
        // Two that match the search, and two cars that don't
        Set<String> matching = Set.of(order.get(5), order.get(20));
        matching.forEach(carId -> promote(admin, carId, Map.of("sponsored", true)));
        Set<String> others = Set.of(createCar(seller, new BigDecimal("1000")), createCar(seller, new BigDecimal("2000")));
        others.forEach(carId -> promote(admin, carId, Map.of("sponsored", true)));

        // 25 matching cars make 3 places (1, 11, 21): the two that match, then one that doesn't, which adds a place
        List<String> found = searchIds("/api/cars?size=50&seed=1&q=" + word);
        assertThat(found).hasSize(26);
        assertThat(Set.of(found.get(0), found.get(10))).isEqualTo(matching);
        assertThat(others).contains(found.get(20));
        List<String> rest = new ArrayList<>(order);
        rest.removeAll(matching);
        assertThat(found.stream().filter(carId -> !matching.contains(carId) && !others.contains(carId)).toList())
                .as("the others keep their order").isEqualTo(rest);

        // Page by page, nothing is shown twice or left out, with the same seed
        for (int size : List.of(20, 7)) {
            List<String> pages = new ArrayList<>();
            for (int page = 0; page * size < 26; page++) {
                pages.addAll(searchIds("/api/cars?seed=1&q=" + word + "&size=" + size + "&page=" + page));
            }
            assertThat(pages).as("pages of " + size).isEqualTo(found);
        }
        // Whatever the order chosen, and in a random order: some seed puts the other one first
        assertThat(matching).contains(searchIds("/api/cars?sort=price-desc&seed=1&q=" + word).getFirst());
        assertThat(IntStream.range(0, 20).mapToObj(seed -> searchIds("/api/cars?size=1&seed=" + seed + "&q=" + word)
                .getFirst()).collect(Collectors.toSet())).isEqualTo(matching);

        // A seller's own page and the admin list keep the plain order
        assertThat(searchIds("/api/cars?size=50&sellerId=" + sellerId).subList(2, 27)).isEqualTo(order);
        assertThat(as(admin).getForObject("/api/admin/cars?size=50&q=" + word, CarPage.class).items().stream()
                .map(CarResponse::getId).toList()).isEqualTo(order);
    }

    @Test
    void theHomePageGetsOnlyPriorityCars() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        createCustomer(seller);
        Set<String> priority = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            String carId = createCar(seller, new BigDecimal("9000"));
            promote(admin, carId, Map.of("sponsored", true));
            priority.add(carId);
        }
        createCar(seller, new BigDecimal("9000"));

        CarPage page = rest.getForObject("/api/cars?priority=true&size=6&seed=3", CarPage.class);
        assertThat(page.items()).extracting(CarResponse::getId).containsExactlyInAnyOrderElementsOf(priority);
        assertThat(page.totalItems()).isEqualTo(3);
        assertThat(rest.getForObject("/api/cars?priority=true&size=6&seed=3", CarPage.class).items())
                .extracting(CarResponse::getId).as("the same seed, the same order")
                .containsExactlyElementsOf(page.items().stream().map(CarResponse::getId).toList());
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
