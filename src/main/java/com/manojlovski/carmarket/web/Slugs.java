package com.manojlovski.carmarket.web;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// Readable page addresses, such as /cars/volkswagen-golf-7-2018-1b2c3d4e-... and /sellers/auto-plus-1b2c...:
// the words help people and search engines, and the id at the end is what finds the car or seller, so an old
// address keeps working after the car is edited (the page then moves to the new one).
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Slugs {

    private static final int MAX_LENGTH = 60;

    private static final Pattern TRAILING_ID =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    // Macedonian letters first, then the other Cyrillic ones, written in Latin letters
    private static final Map<Character, String> CYRILLIC = Map.ofEntries(
            Map.entry('а', "a"), Map.entry('б', "b"), Map.entry('в', "v"), Map.entry('г', "g"), Map.entry('д', "d"),
            Map.entry('ѓ', "gj"), Map.entry('е', "e"), Map.entry('ж', "zh"), Map.entry('з', "z"), Map.entry('ѕ', "dz"),
            Map.entry('и', "i"), Map.entry('ј', "j"), Map.entry('к', "k"), Map.entry('л', "l"), Map.entry('љ', "lj"),
            Map.entry('м', "m"), Map.entry('н', "n"), Map.entry('њ', "nj"), Map.entry('о', "o"), Map.entry('п', "p"),
            Map.entry('р', "r"), Map.entry('с', "s"), Map.entry('т', "t"), Map.entry('ќ', "kj"), Map.entry('у', "u"),
            Map.entry('ф', "f"), Map.entry('х', "h"), Map.entry('ц', "c"), Map.entry('ч', "ch"), Map.entry('џ', "dzh"),
            Map.entry('ш', "sh"), Map.entry('ђ', "dj"), Map.entry('ћ', "c"), Map.entry('й', "j"), Map.entry('ё', "e"),
            Map.entry('ы', "y"), Map.entry('э', "e"), Map.entry('ю', "yu"), Map.entry('я', "ya"), Map.entry('щ', "sht"),
            Map.entry('ъ', "a"), Map.entry('ь', ""), Map.entry('є', "ie"), Map.entry('і', "i"), Map.entry('ї', "i"));

    // The words joined with hyphens, in lowercase Latin letters and digits only: "Škoda Octavia Combi 2019"
    // becomes "skoda-octavia-combi-2019", "Голф 7" becomes "golf-7". At most 60 characters, cut between words.
    public static String of(Object... parts) {
        String text = Arrays.stream(parts).filter(Objects::nonNull).map(String::valueOf)
                .collect(Collectors.joining(" ")).toLowerCase(Locale.ROOT);
        StringBuilder latin = new StringBuilder(text.length());
        for (char letter : text.toCharArray()) {
            latin.append(CYRILLIC.getOrDefault(letter, String.valueOf(letter)));
        }
        String plain = Normalizer.normalize(latin, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replace("ß", "ss").replace("æ", "ae").replace("ø", "o").replace("đ", "d").replace("ł", "l");
        String slug = plain.replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.length() > MAX_LENGTH) {
            slug = slug.substring(0, MAX_LENGTH);
            int lastHyphen = slug.lastIndexOf('-');
            slug = lastHyphen > 0 ? slug.substring(0, lastHyphen) : slug;
        }
        return slug;
    }

    public static String carSlug(String brand, String model, Integer year) {
        return of(brand, model, year);
    }

    public static String sellerSlug(String name) {
        return of(name);
    }

    // The last part of a car or seller page's address: the slug and the id, or the id alone when there are no words
    public static String key(String slug, String id) {
        return slug == null || slug.isEmpty() ? id : slug + "-" + id;
    }

    // The id at the end of that last part. An address without a slug is the id itself.
    public static String idFromKey(String key) {
        Matcher matcher = TRAILING_ID.matcher(key);
        return matcher.find() ? matcher.group().toLowerCase(Locale.ROOT) : key;
    }
}
