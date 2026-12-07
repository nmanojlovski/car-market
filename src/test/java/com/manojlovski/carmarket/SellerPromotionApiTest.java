package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.service.impl.PromotionServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

// Sellers turning on the orange card and the sponsored placing for their own listings, 30 days each (see the
// README's "Promoting a listing"). Time is moved forward instead of waited for.
class SellerPromotionApiTest extends IntegrationTest {

    private static final MovableClock CLOCK = new MovableClock();

    @TestBean
    private Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @Autowired
    private PromotionServiceImpl promotions;

    @Test
    void aSellerTurnsOnTheOrangeCardFor30Days() {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000"));
        Instant now = CLOCK.instant().truncatedTo(ChronoUnit.SECONDS);

        CarResponse car = promote(seller, carId, Map.of("highlighted", true));
        assertThat(car.isHighlighted()).isTrue();
        assertThat(car.getHighlightedUntil()).isEqualTo(now.plus(Duration.ofDays(30)));
        assertThat(car.isSponsored()).isFalse();
        assertThat(car.getSponsoredUntil()).isNull();
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).isHighlighted()).as("everyone sees it")
                .isTrue();
    }

    @Test
    void bothAtOnce() {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000"));

        CarResponse car = promote(seller, carId, Map.of("highlighted", true, "sponsored", true));
        assertThat(car.isHighlighted()).isTrue();
        assertThat(car.isSponsored()).isTrue();
        assertThat(car.getSponsoredUntil()).isEqualTo(car.getHighlightedUntil());
    }

    @Test
    void onlyForYourOwnListingAndAtLeastOneService() {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000"));
        User other = signUp();
        String url = "/api/cars/" + carId + "/promotions";

        assertThat(send(other, POST, url, Map.of("sponsored", true))).isEqualTo(FORBIDDEN);
        assertThat(rest.postForEntity(url, Map.of("sponsored", true), String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
        ResponseEntity<Map> none = as(seller).postForEntity(url, Map.of("highlighted", false), Map.class);
        assertThat(none.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(none.getBody().get("message")).isEqualTo(PromotionServiceImpl.CHOOSE_ONE);
    }

    @Test
    void turningItOnAgainAddsAnother30Days() {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000"));
        Instant firstEnd = promote(seller, carId, Map.of("sponsored", true)).getSponsoredUntil();

        CLOCK.forward(Duration.ofDays(10));
        assertThat(promote(seller, carId, Map.of("sponsored", true)).getSponsoredUntil())
                .isEqualTo(firstEnd.plus(Duration.ofDays(30)));
    }

    @Test
    void itEndsByItselfAfter30Days() {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000"));
        promote(seller, carId, Map.of("highlighted", true));
        CLOCK.forward(Duration.ofDays(5));
        promote(seller, carId, Map.of("sponsored", true));

        CLOCK.forward(Duration.ofDays(25).plusMinutes(1));
        promotions.endExpired();
        CarResponse car = rest.getForObject("/api/cars/" + carId, CarResponse.class);
        assertThat(car.isHighlighted()).as("its 30 days are up").isFalse();
        assertThat(car.getHighlightedUntil()).isNull();
        assertThat(car.isSponsored()).as("5 days to go").isTrue();

        CLOCK.forward(Duration.ofDays(5));
        promotions.endExpired();
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).isSponsored()).isFalse();
    }

    @Test
    void whatAnAdminTurnedOnStaysOnForGood() {
        User admin = makeAdmin(signUp());
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000"));
        String adminUrl = "/api/admin/cars/" + carId + "/promotion";

        assertThat(send(admin, PUT, adminUrl, Map.of("sponsored", true))).isEqualTo(OK);
        assertThat(promote(seller, carId, Map.of("sponsored", true)).getSponsoredUntil()).as("still for good").isNull();
        CLOCK.forward(Duration.ofDays(60));
        promotions.endExpired();
        assertThat(rest.getForObject("/api/cars/" + carId, CarResponse.class).isSponsored()).isTrue();

        // And an admin turning it off ends what the seller turned on
        promote(seller, carId, Map.of("highlighted", true));
        assertThat(send(admin, PUT, adminUrl, Map.of("highlighted", false))).isEqualTo(OK);
        CarResponse car = rest.getForObject("/api/cars/" + carId, CarResponse.class);
        assertThat(car.isHighlighted()).isFalse();
        assertThat(car.getHighlightedUntil()).isNull();
    }

    private CarResponse promote(User seller, String carId, Map<String, Object> body) {
        ResponseEntity<CarResponse> response = as(seller).exchange("/api/cars/" + carId + "/promotions", POST,
                new HttpEntity<>(body), CarResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(OK);
        return response.getBody();
    }
}
