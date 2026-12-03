package com.manojlovski.carmarket.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.web.servlet.error.ErrorViewResolver;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.View;

import java.nio.charset.StandardCharsets;
import java.util.Map;

// A browser opening an address the site doesn't have (/something-else) gets the web page, still with 404, so the
// page shows its own "not found" message instead of Spring's error page. API addresses and missing files
// (/assets/old.js) keep the usual error. Spring Boot asks this only for requests that accept HTML.
@Component
@RequiredArgsConstructor
public class NotFoundPageResolver implements ErrorViewResolver, Ordered {

    private static final String HTML = "text/html;charset=" + StandardCharsets.UTF_8.name();

    private final WebPages webPages;

    @Override
    public ModelAndView resolveErrorView(HttpServletRequest request, HttpStatus status, Map<String, Object> model) {
        if (status != HttpStatus.NOT_FOUND) {
            return null;
        }
        Object uri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        String path = uri == null ? "" : uri.toString().substring(request.getContextPath().length());
        String lastPart = path.substring(path.lastIndexOf('/') + 1);
        if (path.startsWith("/api/") || path.startsWith("/actuator") || lastPart.contains(".")) {
            return null;
        }
        String html = webPages.notFound(request);
        View page = (pageModel, pageRequest, response) -> {
            response.setContentType(HTML);
            response.getWriter().write(html);
        };
        return new ModelAndView(page);
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
