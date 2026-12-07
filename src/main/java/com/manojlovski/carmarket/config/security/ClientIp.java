package com.manojlovski.carmarket.config.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// The address a request comes from, for the limits on logins and sign-ups and for the "are you human" check.
// Behind a proxy (Render, Cloudflare) the connection comes from the proxy, which puts the visitor's address in a
// header. That header is only read when app.client-ip-header names it: anyone can send any header, so trusting
// one the proxy doesn't set would let them pick a new address for every attempt and never be blocked.
@Component
public class ClientIp {

    private static final String FORWARDED_FOR = "X-Forwarded-For";

    private final String header;

    public ClientIp(@Value("${app.client-ip-header:}") String header) {
        this.header = header.strip();
    }

    public String of(HttpServletRequest request) {
        if (!header.isEmpty()) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank()) {
                String[] addresses = value.split(",");
                // A proxy adds the address it saw at the end of X-Forwarded-For; whatever comes before it was sent
                // by the visitor and could be anything. Other headers (CF-Connecting-IP) hold just the one address.
                String address = header.equalsIgnoreCase(FORWARDED_FOR) ? addresses[addresses.length - 1] : addresses[0];
                return address.strip();
            }
        }
        return request.getRemoteAddr();
    }
}
