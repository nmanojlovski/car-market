package com.manojlovski.carmarket.web;

import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.SellerType;
import com.manojlovski.carmarket.model.enums.Transmission;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

// The HTML of each kind of page: the same React app every time, with the head describing that page
@Component
@RequiredArgsConstructor
public class WebPages {

    private final PageHtml pageHtml;
    private final PublicUrl publicUrl;

    public String home(HttpServletRequest request) {
        PageTexts texts = PageTexts.of(request);
        return pageHtml.render(new PageHtml.Head(texts.language(), texts.homeTitle(), texts.siteDescription(),
                publicUrl.of(request, "/"), null, "website", false, null));
    }

    // The list keeps no canonical address: its filters and pages are each a page of their own
    public String cars(HttpServletRequest request) {
        PageTexts texts = PageTexts.of(request);
        return pageHtml.render(new PageHtml.Head(texts.language(), texts.carsTitle(), texts.siteDescription(),
                null, null, "website", false, null));
    }

    public String car(HttpServletRequest request, WebPageService.CarPage car) {
        PageTexts texts = PageTexts.of(request);
        String url = publicUrl.of(request, "/cars/" + car.key());
        String image = car.photoUrls().isEmpty() ? null : fullUrl(request, car.photoUrls().getFirst());
        return pageHtml.render(new PageHtml.Head(texts.language(),
                texts.carTitle(car.year(), car.brand(), car.model(), car.price(), car.currency()),
                texts.carDescription(car.year(), car.mileage(), car.fuelType(), car.transmission(), car.power(),
                        car.description()),
                url, image, "product", false, structuredData(request, car, url)));
    }

    public String seller(HttpServletRequest request, WebPageService.SellerPage seller) {
        PageTexts texts = PageTexts.of(request);
        String image = seller.coverPhotoUrl() == null ? null : fullUrl(request, seller.coverPhotoUrl());
        return pageHtml.render(new PageHtml.Head(texts.language(), texts.sellerTitle(seller.name()),
                texts.sellerDescription(seller.name(), seller.carCount()),
                publicUrl.of(request, "/sellers/" + seller.key()), image, "profile", false, null));
    }

    // Logging in, signing up, your own cars and settings, the admin page: nothing for search engines
    public String privatePage(HttpServletRequest request) {
        PageTexts texts = PageTexts.of(request);
        return pageHtml.render(new PageHtml.Head(texts.language(), texts.siteName(), texts.siteDescription(),
                null, null, "website", true, null));
    }

    // Answered with 404, so search engines drop the address; the page itself shows its "not found" message
    public String notFound(HttpServletRequest request) {
        PageTexts texts = PageTexts.of(request);
        return pageHtml.render(new PageHtml.Head(texts.language(), texts.notFoundTitle(), texts.siteDescription(),
                null, null, "website", true, null));
    }

    // Search engines and link previews need a full address. R2's are full already; the local folder's are on
    // this site.
    private String fullUrl(HttpServletRequest request, String url) {
        return url.startsWith("/") ? publicUrl.of(request, url) : url;
    }

    // The car described for search engines in schema.org terms (https://schema.org/Car), so they can show its
    // price and details in their results
    private Map<String, Object> structuredData(HttpServletRequest request, WebPageService.CarPage car, String url) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("@context", "https://schema.org");
        data.put("@type", "Car");
        data.put("name", car.year() + " " + car.brand() + " " + car.model());
        data.put("url", url);
        data.put("brand", Map.of("@type", "Brand", "name", car.brand()));
        data.put("model", car.model());
        data.put("vehicleModelDate", String.valueOf(car.year()));
        if (car.mileage() != null) {
            data.put("mileageFromOdometer", quantity(car.mileage(), "KMT"));
        }
        if (car.fuelType() != null) {
            data.put("fuelType", fuel(car.fuelType()));
        }
        if (car.transmission() != null) {
            data.put("vehicleTransmission", car.transmission() == Transmission.AUTOMATIC ? "Automatic" : "Manual");
        }
        if (car.color() != null) {
            data.put("color", car.color());
        }
        if (car.engineSize() != null || car.power() != null) {
            Map<String, Object> engine = new LinkedHashMap<>();
            engine.put("@type", "EngineSpecification");
            if (car.engineSize() != null) {
                engine.put("engineDisplacement", quantity(car.engineSize(), "CMQ"));
            }
            if (car.power() != null) {
                engine.put("enginePower", quantity(car.power(), "BHP"));
            }
            data.put("vehicleEngine", engine);
        }
        if (car.description() != null && !car.description().isBlank()) {
            data.put("description", car.description());
        }
        if (!car.photoUrls().isEmpty()) {
            data.put("image", car.photoUrls().stream().map(photoUrl -> fullUrl(request, photoUrl)).toList());
        }
        Map<String, Object> offer = new LinkedHashMap<>();
        offer.put("@type", "Offer");
        offer.put("price", car.price().stripTrailingZeros().toPlainString());
        offer.put("priceCurrency", car.currency().name());
        offer.put("availability", "https://schema.org/InStock");
        offer.put("url", url);
        offer.put("seller", Map.of("@type", car.sellerType() == SellerType.COMPANY ? "AutoDealer" : "Person",
                "name", car.sellerName()));
        data.put("offers", offer);
        return data;
    }

    private static Map<String, Object> quantity(int value, String unitCode) {
        return Map.of("@type", "QuantitativeValue", "value", value, "unitCode", unitCode);
    }

    private static String fuel(FuelType fuelType) {
        return switch (fuelType) {
            case PETROL -> "Gasoline";
            case DIESEL -> "Diesel";
            case HYBRID -> "Hybrid";
            case ELECTRIC -> "Electric";
            case LPG -> "LPG";
        };
    }
}
