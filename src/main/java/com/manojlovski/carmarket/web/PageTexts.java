package com.manojlovski.carmarket.web;

import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.Transmission;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// The words in a page's title and description, which search engines and link previews (Facebook, Viber...)
// show. They follow the same rule as the web page itself: Macedonian when the browser asks for it first,
// English otherwise. The numbers are written the same way as on the page too ("€10,500" or "10.500 €").
public record PageTexts(String language) {

    private static final String SITE = "Car Market";

    public static PageTexts of(HttpServletRequest request) {
        return new PageTexts(prefersEnglish(request.getHeader(HttpHeaders.ACCEPT_LANGUAGE)) ? "en" : "mk");
    }

    // The language of the request being handled, for the emails it causes. The web page sends its own language
    // choice with every API request. Macedonian outside a request.
    public static String currentLanguage() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? of(attributes.getRequest()).language() : "mk";
    }

    // Macedonian is the main language: English only when the request asks for English first. The web page sends
    // its own language choice with every API request, and a browser's page request has only the browser's.
    private static boolean prefersEnglish(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return false;
        }
        try {
            List<Locale.LanguageRange> ranges = Locale.LanguageRange.parse(acceptLanguage);
            return !ranges.isEmpty() && ranges.getFirst().getRange().startsWith("en");
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean mk() {
        return "mk".equals(language);
    }

    public String siteName() {
        return SITE;
    }

    public String homeTitle() {
        return SITE + " · " + (mk() ? "Половни автомобили за продажба во Македонија" : "Used cars for sale in Macedonia");
    }

    public String siteDescription() {
        return mk()
                ? "Купи или продај половен автомобил од приватни продавачи и автосалони низ Македонија: пребарувај по марка, цена, година, километража и општина."
                : "Buy and sell used cars from private sellers and dealers across Macedonia: search by brand, price, year, mileage and municipality.";
    }

    public String carsTitle() {
        return (mk() ? "Автомобили за продажба" : "Cars for sale") + " · " + SITE;
    }

    public String notFoundTitle() {
        return (mk() ? "Страницата не е пронајдена" : "Page not found") + " · " + SITE;
    }

    // "2018 Volkswagen Golf 7 · €10,500 · Car Market"
    public String carTitle(int year, String brand, String model, BigDecimal price, Currency currency) {
        return year + " " + brand + " " + model + " · " + price(price, currency) + " · " + SITE;
    }

    // "2018 · 150,000 km · Diesel · Manual · 110 hp. Well kept, one owner…"
    public String carDescription(int year, Integer mileage, FuelType fuelType, Transmission transmission, Integer power,
                                 String description) {
        List<String> facts = new ArrayList<>();
        facts.add(String.valueOf(year));
        if (mileage != null) {
            facts.add(number(mileage) + (mk() ? " км" : " km"));
        }
        if (fuelType != null) {
            facts.add(fuel(fuelType));
        }
        if (transmission != null) {
            facts.add(transmission == Transmission.AUTOMATIC ? (mk() ? "Автоматски" : "Automatic") : (mk() ? "Рачен" : "Manual"));
        }
        if (power != null) {
            facts.add(number(power) + (mk() ? " КС" : " hp"));
        }
        String summary = String.join(" · ", facts);
        String words = snippet(description, 160 - summary.length() - 2);
        return words.isEmpty() ? summary : summary + ". " + words;
    }

    public String sellerTitle(String name) {
        return name + " · " + SITE;
    }

    // "Auto Plus on Car Market: 3 cars for sale."
    public String sellerDescription(String name, long carCount) {
        if (mk()) {
            return carCount == 0 ? name + " на " + SITE + "."
                    : name + " на " + SITE + ": " + carCount + (carCount == 1 ? " автомобил" : " автомобили") + " за продажба.";
        }
        return carCount == 0 ? name + " on " + SITE + "."
                : name + " on " + SITE + ": " + carCount + (carCount == 1 ? " car" : " cars") + " for sale.";
    }

    private String fuel(FuelType fuelType) {
        return switch (fuelType) {
            case PETROL -> mk() ? "Бензин" : "Petrol";
            case DIESEL -> mk() ? "Дизел" : "Diesel";
            case HYBRID -> mk() ? "Хибрид" : "Hybrid";
            case ELECTRIC -> mk() ? "Електричен" : "Electric";
            case LPG -> mk() ? "Плин (LPG)" : "LPG";
        };
    }

    // "€10,500" or "MKD 615,000" in English, "10.500 €" or "615.000 ден." in Macedonian, as the web page writes them
    String price(BigDecimal price, Currency currency) {
        boolean whole = price.stripTrailingZeros().scale() <= 0;
        BigDecimal rounded = price.setScale(whole ? 0 : 2, RoundingMode.HALF_UP);
        String digits = rounded.toPlainString();
        String integer = digits.contains(".") ? digits.substring(0, digits.indexOf('.')) : digits;
        String cents = digits.contains(".") ? digits.substring(digits.indexOf('.') + 1) : "";
        if (mk()) {
            String amount = group(integer, '.') + (cents.isEmpty() ? "" : "," + cents);
            return amount + (currency == Currency.MKD ? " ден." : " €");
        }
        String amount = group(integer, ',') + (cents.isEmpty() ? "" : "." + cents);
        return currency == Currency.MKD ? "MKD " + amount : "€" + amount;
    }

    String number(long value) {
        return group(String.valueOf(value), mk() ? '.' : ',');
    }

    private static String group(String digits, char separator) {
        StringBuilder grouped = new StringBuilder();
        int start = digits.startsWith("-") ? 1 : 0;
        for (int i = start; i < digits.length(); i++) {
            if (i > start && (digits.length() - i) % 3 == 0) {
                grouped.append(separator);
            }
            grouped.append(digits.charAt(i));
        }
        return (start == 1 ? "-" : "") + grouped;
    }

    // The start of the seller's own description on one line, cut between words with "…" when it is longer
    static String snippet(String text, int maxLength) {
        if (text == null || maxLength < 20) {
            return "";
        }
        String line = text.replaceAll("\\s+", " ").strip();
        if (line.length() <= maxLength) {
            return line;
        }
        String cut = line.substring(0, maxLength - 1);
        int lastSpace = cut.lastIndexOf(' ');
        return (lastSpace > maxLength / 2 ? cut.substring(0, lastSpace) : cut).strip() + "…";
    }
}
