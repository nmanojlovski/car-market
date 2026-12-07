package com.manojlovski.carmarket.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manojlovski.carmarket.config.security.HumanCheck;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// The web page's index.html (built by Vite into static/) with the head filled in for one page: its title,
// description and preview, so search engines and link previews, which don't run the page's JavaScript, still
// see what the page is about. The rest of the page is the usual React app.
@Slf4j
@Component
@RequiredArgsConstructor
public class PageHtml {

    // What a page's head says about it. canonicalUrl, imageUrl and structuredData may be null.
    public record Head(String language, String title, String description, String canonicalUrl, String imageUrl,
                       String type, boolean noindex, Object structuredData) {
    }

    private static final String TEMPLATE = "static/index.html";

    // Used when the web page hasn't been built (e.g. tests run with -Dskip.npm), so the pages still answer
    private static final String FALLBACK = """
            <!doctype html>
            <html lang="en">
            <head>
                <meta charset="utf-8">
                <title>Car Market</title>
            </head>
            <body>
            <div id="root"></div>
            </body>
            </html>
            """;

    private static final Pattern TITLE = Pattern.compile("<title>.*?</title>", Pattern.DOTALL);
    private static final Pattern HTML_LANG = Pattern.compile("<html lang=\"[^\"]*\"");

    private final ObjectMapper objectMapper;
    private final HumanCheck humanCheck;

    public String render(Head head) {
        String html = HTML_LANG.matcher(template()).replaceFirst(Matcher.quoteReplacement("<html lang=\"" + head.language() + "\""));
        String tags = headTags(head);
        Matcher title = TITLE.matcher(html);
        if (title.find()) {
            return html.substring(0, title.start()) + tags + html.substring(title.end());
        }
        return html.replaceFirst("</head>", Matcher.quoteReplacement(tags + "\n</head>"));
    }

    // Read on every request: the file is small, and a rebuilt web page is served without a restart
    private String template() {
        ClassPathResource resource = new ClassPathResource(TEMPLATE);
        if (!resource.exists()) {
            log.warn("{} is missing (the web page isn't built), serving a bare page", TEMPLATE);
            return FALLBACK;
        }
        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.warn("Couldn't read {}, serving a bare page", TEMPLATE, e);
            return FALLBACK;
        }
    }

    private String headTags(Head head) {
        List<String> tags = new ArrayList<>();
        tags.add("<title>" + escape(head.title()) + "</title>");
        tags.add(meta("name", "description", head.description()));
        if (head.noindex()) {
            tags.add(meta("name", "robots", "noindex"));
        }
        if (head.canonicalUrl() != null) {
            tags.add("<link rel=\"canonical\" href=\"" + escape(head.canonicalUrl()) + "\">");
        }
        tags.add(meta("property", "og:site_name", "Car Market"));
        tags.add(meta("property", "og:type", head.type()));
        tags.add(meta("property", "og:title", head.title()));
        tags.add(meta("property", "og:description", head.description()));
        if (head.canonicalUrl() != null) {
            tags.add(meta("property", "og:url", head.canonicalUrl()));
        }
        if (head.imageUrl() != null) {
            tags.add(meta("property", "og:image", head.imageUrl()));
        }
        tags.add(meta("name", "twitter:card", head.imageUrl() != null ? "summary_large_image" : "summary"));
        if (head.structuredData() != null) {
            tags.add("<script type=\"application/ld+json\">" + json(head.structuredData()) + "</script>");
        }
        // The page shows the "are you human" widget (HumanCheck.jsx) only when this is here
        if (humanCheck.siteKey() != null) {
            tags.add(meta("name", "turnstile-site-key", humanCheck.siteKey()));
        }
        return String.join("\n    ", tags);
    }

    private static String meta(String attribute, String name, String content) {
        return "<meta " + attribute + "=\"" + name + "\" content=\"" + escape(content) + "\">";
    }

    // Sellers write the car names, descriptions and their own names, so everything is escaped
    private static String escape(String text) {
        return HtmlUtils.htmlEscape(text, StandardCharsets.UTF_8.name());
    }

    // JSON for inside a <script> tag: a "</script>" in a seller's text must not end it
    private String json(Object data) {
        try {
            return objectMapper.writeValueAsString(data)
                    .replace("<", "\\u003c").replace(">", "\\u003e").replace("&", "\\u0026");
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Couldn't write the page's structured data", e);
        }
    }
}
