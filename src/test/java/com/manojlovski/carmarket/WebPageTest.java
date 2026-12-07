package com.manojlovski.carmarket;

import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.web.Slugs;
import org.junit.jupiter.api.Test;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings.Redirects;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// The web page's own addresses: every page is the React app with a head describing it, car and seller pages have
// readable addresses, and sitemap.xml and robots.txt tell search engines what to read
class WebPageTest extends IntegrationTest {

    @Test
    void slugsAreLowercaseLatinWords() {
        assertThat(Slugs.of("Škoda", "Octavia Combi", 2019)).isEqualTo("skoda-octavia-combi-2019");
        assertThat(Slugs.of("Mercedes-Benz", "C 220 d", 2016)).isEqualTo("mercedes-benz-c-220-d-2016");
        assertThat(Slugs.of("Голф", "7")).isEqualTo("golf-7");
        assertThat(Slugs.of("Ауто Плус ДООЕЛ Скопје")).isEqualTo("auto-plus-dooel-skopje");
        assertThat(Slugs.of("Ѓорѓи Џамбаз Шушулков")).isEqualTo("gjorgji-dzhambaz-shushulkov");
        assertThat(Slugs.of("  ***  ")).isEmpty();
        assertThat(Slugs.of("word ".repeat(30))).hasSizeLessThanOrEqualTo(60).doesNotEndWith("-");

        String id = "0f8fad5b-d9cb-469f-a165-70867728950e";
        assertThat(Slugs.idFromKey("volkswagen-golf-7-2018-" + id)).isEqualTo(id);
        assertThat(Slugs.idFromKey(id)).isEqualTo(id);
        assertThat(Slugs.idFromKey("not-an-id")).isEqualTo("not-an-id");
    }

    @Test
    void carPagesHaveReadableAddressesAndDescribeTheCar() {
        User seller = signUp();
        String sellerId = createCustomer(seller);
        Map<String, Object> body = new HashMap<>(carBody("Škoda", new BigDecimal("10500")));
        body.put("model", "Octavia Combi");
        body.put("power", 150);
        body.put("description", "One owner, full service history.");
        String carId = createCar(seller, body);

        CarResponse car = rest.getForObject("/api/cars/" + carId, CarResponse.class);
        assertThat(car.getSlug()).isEqualTo("skoda-octavia-combi-2019");
        assertThat(car.getSellerSlug()).isEqualTo(Slugs.of("Seller " + seller.username()));
        String path = "/cars/skoda-octavia-combi-2019-" + carId;

        ResponseEntity<String> page = html(path, "en-GB,en;q=0.9");
        assertThat(page.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(page.getHeaders().getContentType().isCompatibleWith(MediaType.TEXT_HTML)).isTrue();
        assertThat(page.getHeaders().getCacheControl()).isEqualTo("no-cache");
        String html = page.getBody();
        assertThat(html).contains("<html lang=\"en\"")
                .contains("<title>2019 Škoda Octavia Combi · €10,500 · Car Market</title>")
                .contains("content=\"2019 · 120,000 km · Diesel · Manual · 150 hp. One owner, full service history.\"")
                .contains("<link rel=\"canonical\" href=\"http://localhost:")
                .contains(path + "\">")
                .contains("<meta property=\"og:image\" content=\"http://localhost:")
                .contains("/api/photos/" + car.getPhotoIds().getFirst() + "\">")
                .contains("\"@type\":\"Car\"").contains("\"priceCurrency\":\"EUR\"").contains("\"price\":\"10500\"")
                .doesNotContain("noindex");

        // In Macedonian for a browser that asks for it first
        String macedonian = html(path, "mk,en;q=0.8").getBody();
        assertThat(macedonian).contains("<html lang=\"mk\"")
                .contains("<title>2019 Škoda Octavia Combi · 10.500 € · Car Market</title>")
                .contains("2019 · 120.000 км · Дизел · Рачен · 150 КС");

        // And in Albanian
        String albanian = html(path, "sq-MK,sq;q=0.9,mk;q=0.8").getBody();
        assertThat(albanian).contains("<html lang=\"sq\"")
                .contains("<title>2019 Škoda Octavia Combi · 10.500 € · Car Market</title>")
                .contains("2019 · 120.000 km · Naftë · Manual · 150 KF");

        // An address with no words, or old ones, moves to the current address, keeping the query
        ResponseEntity<String> bare = html("/cars/" + carId + "?from=old", null);
        assertThat(bare.getStatusCode()).isEqualTo(HttpStatus.MOVED_PERMANENTLY);
        assertThat(bare.getHeaders().getLocation()).hasToString(path + "?from=old");
        body.put("model", "Superb");
        assertThat(putCar(seller, "/api/cars/" + carId, body, List.of())).isEqualTo(HttpStatus.OK);
        assertThat(html(path, null).getHeaders().getLocation()).hasToString("/cars/skoda-superb-2019-" + carId);

        // A car that doesn't exist, or whose seller is blocked, is a 404 that search engines shouldn't keep
        ResponseEntity<String> missing = html("/cars/audi-a4-2019-0f8fad5b-d9cb-469f-a165-70867728950e", null);
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(missing.getBody()).contains("<meta name=\"robots\" content=\"noindex\">");
        assertThat(html("/cars/whatever", null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        block(seller);
        assertThat(html("/cars/skoda-superb-2019-" + carId, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(html("/sellers/" + sellerId, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void sellerTextsAreEscaped() {
        User seller = signUp();
        String sellerId = as(seller).exchange("/api/customers", HttpMethod.POST,
                new HttpEntity<>(customerBody("Bad \"</title><script>alert(1)</script>")), CustomerResponse.class)
                .getBody().getId();
        Map<String, Object> body = new HashMap<>(carBody("Audi", new BigDecimal("9000")));
        body.put("model", "</script><i>x</i>");
        body.put("description", "<img src=x onerror=alert(3)>");
        String carId = createCar(seller, body);

        String sellerKey = Slugs.key(Slugs.of("Bad \"</title><script>alert(1)</script>"), sellerId);
        assertThat(sellerKey).startsWith("bad-title-script-alert-1-script-");
        String sellerPage = html("/sellers/" + sellerKey, null).getBody();
        assertThat(sellerPage).contains("<title>Bad &quot;&lt;/title&gt;&lt;script&gt;alert(1)&lt;/script&gt; · Car Market</title>")
                .contains("1 car for sale").doesNotContain("<script>alert");

        String carKey = Slugs.key(Slugs.of("Audi", "</script><i>x</i>", 2019), carId);
        assertThat(carKey).startsWith("audi-script-i-x-i-2019-");
        String carPage = html("/cars/" + carKey, null).getBody();
        assertThat(carPage).doesNotContain("<i>x").doesNotContain("<img src=x")
                .contains("<title>2019 Audi &lt;/script&gt;&lt;i&gt;x&lt;/i&gt; · €9,000 · Car Market</title>")
                .contains("\"model\":\"\\u003c/script\\u003e\\u003ci\\u003ex\\u003c/i\\u003e\"");
    }

    @Test
    void otherPagesAndUnknownAddresses() {
        String home = html("/", null).getBody();
        assertThat(home).contains("<title>Car Market · Used cars for sale in Macedonia</title>")
                .contains("<link rel=\"canonical\" href=\"http://localhost:");
        assertThat(html("/cars?brand=Audi&page=2", null).getBody()).contains("<title>Cars for sale · Car Market</title>");

        // Pages behind a login are still the app (it sends visitors to log in), but not for search engines
        for (String path : List.of("/login", "/signup", "/terms", "/privacy", "/verify-email", "/forgot-password", "/reset-password",
                "/my-cars", "/favorites", "/settings", "/settings/login", "/admin", "/admin/reports")) {
            ResponseEntity<String> page = html(path, null);
            assertThat(page.getStatusCode()).as(path).isEqualTo(HttpStatus.OK);
            assertThat(page.getBody()).as(path).contains("<meta name=\"robots\" content=\"noindex\">");
        }

        // An address the site doesn't have: the app with 404, so it can show its "not found" page
        ResponseEntity<String> unknown = html("/no/such/page", "mk");
        assertThat(unknown.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(unknown.getBody()).contains("<title>Страницата не е пронајдена · Car Market</title>")
                .contains("noindex");

        // The API and missing files keep their usual errors, and the API still needs a login where it did
        ResponseEntity<String> api = rest.getForEntity("/api/no-such-thing", String.class);
        assertThat(api.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        ResponseEntity<String> file = html("/assets/missing.js", null);
        assertThat(file.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(file.getBody()).doesNotContain("Car Market");
        assertThat(rest.getForEntity("/api/customers", String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(rest.getForEntity("/actuator/health", String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void sitemapListsEveryPublicCarAndSellerAndRobotsPointsToIt() {
        User seller = signUp();
        String sellerId = createCustomer(seller);
        String carId = createCar(seller, carBody("Audi", new BigDecimal("9000")));
        User blocked = signUp();
        createCustomer(blocked);
        String hiddenCarId = createCar(blocked, carBody("BMW", new BigDecimal("9000")));
        block(blocked);

        ResponseEntity<String> sitemap = rest.getForEntity("/sitemap.xml", String.class);
        assertThat(sitemap.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(sitemap.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_XML)).isTrue();
        assertThat(sitemap.getBody()).startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
                .contains("/cars/audi-a4-2019-" + carId + "</loc><lastmod>")
                .contains("/sellers/" + Slugs.key(Slugs.of("Seller " + seller.username()), sellerId) + "</loc>")
                .doesNotContain(hiddenCarId);

        String robots = rest.getForObject("/robots.txt", String.class);
        assertThat(robots).contains("Disallow: /admin").contains("Disallow: /my-cars").contains("Disallow: /reset-password")
                .containsPattern("Sitemap: http://localhost:\\d+/sitemap.xml");
    }

    // The page as a browser asks for it: HTML first, in the given language (English when none is given, since
    // Macedonian is what a request with no language gets). Redirects come back as they are, to check where they point.
    private ResponseEntity<String> html(String path, String acceptLanguage) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.TEXT_HTML, MediaType.ALL));
        headers.set(HttpHeaders.ACCEPT_LANGUAGE, acceptLanguage != null ? acceptLanguage : "en");
        return rest.withRequestFactorySettings(settings -> settings.withRedirects(Redirects.DONT_FOLLOW))
                .exchange(path, HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }

    private void block(User user) {
        var account = accountRepository.findById(user.accountId()).orElseThrow();
        account.setBlocked(true);
        accountRepository.save(account);
    }
}
