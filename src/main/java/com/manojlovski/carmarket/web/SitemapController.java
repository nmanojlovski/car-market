package com.manojlovski.carmarket.web;

import com.manojlovski.carmarket.repository.CarRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// What search engines read first: robots.txt says which pages to leave alone and where the sitemap is, and
// sitemap.xml lists every page worth finding (the home page, the car list, every car and every seller selling one).
@RestController
@RequiredArgsConstructor
public class SitemapController {

    // A sitemap may list at most 50,000 addresses. Past that it would need splitting into several files.
    private static final int MAX_URLS = 50_000;

    private static final MediaType XML = new MediaType(MediaType.APPLICATION_XML, StandardCharsets.UTF_8);
    private static final MediaType TEXT = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

    private final WebPageService webPageService;
    private final PublicUrl publicUrl;

    @GetMapping("/robots.txt")
    public ResponseEntity<String> robots(HttpServletRequest request) {
        String robots = """
                User-agent: *
                Disallow: /admin
                Disallow: /my-cars
                Disallow: /favorites
                Disallow: /settings
                Disallow: /login
                Disallow: /signup
                Disallow: /terms
                Disallow: /privacy
                Disallow: /verify-email
                Disallow: /forgot-password
                Disallow: /reset-password

                Sitemap: %s
                """.formatted(publicUrl.of(request, "/sitemap.xml"));
        return ResponseEntity.ok().contentType(TEXT).cacheControl(CacheControl.maxAge(Duration.ofHours(1))).body(robots);
    }

    @GetMapping("/sitemap.xml")
    public ResponseEntity<String> sitemap(HttpServletRequest request) {
        List<CarRepository.PublicCar> cars = webPageService.findPublicCars();

        // Each seller once, last changed when they or their newest car were
        Map<String, Instant> sellers = new LinkedHashMap<>();
        Map<String, String> sellerKeys = new LinkedHashMap<>();
        for (CarRepository.PublicCar car : cars) {
            Instant changed = later(car.getSellerUpdatedAt(), car.getUpdatedAt());
            sellers.merge(car.getSellerId(), changed, SitemapController::later);
            sellerKeys.putIfAbsent(car.getSellerId(), Slugs.key(Slugs.sellerSlug(car.getSellerName()), car.getSellerId()));
        }

        StringBuilder xml = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                """);
        int count = 0;
        count += url(xml, publicUrl.of(request, "/"), null);
        count += url(xml, publicUrl.of(request, "/cars"), null);
        for (CarRepository.PublicCar car : cars) {
            if (count >= MAX_URLS) {
                break;
            }
            String key = Slugs.key(Slugs.carSlug(car.getBrand(), car.getModel(), car.getYear()), car.getId());
            count += url(xml, publicUrl.of(request, "/cars/" + key), car.getUpdatedAt());
        }
        for (Map.Entry<String, Instant> seller : sellers.entrySet()) {
            if (count >= MAX_URLS) {
                break;
            }
            count += url(xml, publicUrl.of(request, "/sellers/" + sellerKeys.get(seller.getKey())), seller.getValue());
        }
        xml.append("</urlset>\n");
        return ResponseEntity.ok().contentType(XML).cacheControl(CacheControl.maxAge(Duration.ofHours(1))).body(xml.toString());
    }

    private static int url(StringBuilder xml, String location, Instant lastModified) {
        xml.append("  <url><loc>").append(HtmlUtils.htmlEscape(location)).append("</loc>");
        if (lastModified != null) {
            xml.append("<lastmod>").append(DateTimeFormatter.ISO_LOCAL_DATE.format(lastModified.atOffset(ZoneOffset.UTC)))
                    .append("</lastmod>");
        }
        xml.append("</url>\n");
        return 1;
    }

    private static Instant later(Instant first, Instant second) {
        if (first == null) {
            return second;
        }
        return second == null || first.isAfter(second) ? first : second;
    }
}
