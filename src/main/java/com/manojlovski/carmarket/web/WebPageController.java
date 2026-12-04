package com.manojlovski.carmarket.web;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

// The web page's addresses (/, /cars, /cars/{slug}-{id}, /sellers/{slug}-{id}, /admin...), each answered with the
// React app and a head describing that page. Any other address without a file extension gets the app too, with
// 404 (see NotFoundPageResolver), and the app shows its "not found" page.
@Controller
@RequiredArgsConstructor
public class WebPageController {

    private static final MediaType HTML = new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8);

    private final WebPages webPages;
    private final WebPageService webPageService;

    @GetMapping("/")
    public ResponseEntity<String> home(HttpServletRequest request) {
        return page(HttpStatus.OK, webPages.home(request));
    }

    @GetMapping("/cars")
    public ResponseEntity<String> cars(HttpServletRequest request) {
        return page(HttpStatus.OK, webPages.cars(request));
    }

    // An address with old words (the car was edited since) or none at all moves to the car's current one, so each
    // car has exactly one address. A car that doesn't exist, or whose seller is blocked, answers 404.
    @GetMapping("/cars/{key}")
    public ResponseEntity<String> car(@PathVariable String key, HttpServletRequest request) {
        Optional<WebPageService.CarPage> car = webPageService.findCar(Slugs.idFromKey(key));
        if (car.isEmpty()) {
            return page(HttpStatus.NOT_FOUND, webPages.notFound(request));
        }
        if (!key.equals(car.get().key())) {
            return movedTo("/cars/" + car.get().key(), request);
        }
        return page(HttpStatus.OK, webPages.car(request, car.get()));
    }

    @GetMapping("/sellers/{key}")
    public ResponseEntity<String> seller(@PathVariable String key, HttpServletRequest request) {
        Optional<WebPageService.SellerPage> seller = webPageService.findSeller(Slugs.idFromKey(key));
        if (seller.isEmpty()) {
            return page(HttpStatus.NOT_FOUND, webPages.notFound(request));
        }
        if (!key.equals(seller.get().key())) {
            return movedTo("/sellers/" + seller.get().key(), request);
        }
        return page(HttpStatus.OK, webPages.seller(request, seller.get()));
    }

    // /profile and /account are old addresses the app itself moves to the settings page
    // /terms and /privacy are here (so, noindex) only while their texts are drafts nobody has checked: move them
    // out of this list, and out of robots.txt, once a lawyer has approved the final texts.
    @GetMapping({"/login", "/signup", "/terms", "/privacy", "/verify-email", "/forgot-password", "/reset-password",
            "/my-cars", "/favorites", "/settings", "/settings/{section}", "/admin", "/admin/{tab}", "/profile", "/account"})
    public ResponseEntity<String> privatePage(HttpServletRequest request) {
        return page(HttpStatus.OK, webPages.privatePage(request));
    }

    // Never cached, so a new version of the web page (new script names under /assets) loads at once. The words in
    // the head follow the browser's language.
    private static ResponseEntity<String> page(HttpStatus status, String html) {
        return ResponseEntity.status(status)
                .contentType(HTML)
                .cacheControl(CacheControl.noCache())
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT_LANGUAGE)
                .body(html);
    }

    private static ResponseEntity<String> movedTo(String path, HttpServletRequest request) {
        String query = request.getQueryString();
        return ResponseEntity.status(HttpStatus.MOVED_PERMANENTLY)
                .header(HttpHeaders.LOCATION, request.getContextPath() + path + (query == null ? "" : "?" + query))
                .build();
    }
}
