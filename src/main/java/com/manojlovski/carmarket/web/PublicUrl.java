package com.manojlovski.carmarket.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.Optional;

// The site's full address, such as https://carmarket.mk, for the links that must be complete: the canonical
// address and preview image of a page, and the addresses in sitemap.xml. Set it with PUBLIC_URL in production
// (behind a proxy the request may say http:// or an internal host name); without it, the address the request
// came to is used, which is right when running locally.
@Component
public class PublicUrl {

    private final String configured;

    public PublicUrl(@Value("${app.public-url:}") String configured) {
        this.configured = configured.strip().replaceAll("/+$", "");
    }

    public String of(HttpServletRequest request, String path) {
        return base(request) + path;
    }

    // The address as set, never taken from a request: links in emails must not follow a request's Host header.
    // Empty when not set.
    public Optional<String> configured() {
        return configured.isEmpty() ? Optional.empty() : Optional.of(configured);
    }

    private String base(HttpServletRequest request) {
        return configured.isEmpty() ? ServletUriComponentsBuilder.fromContextPath(request).build().toUriString() : configured;
    }
}
