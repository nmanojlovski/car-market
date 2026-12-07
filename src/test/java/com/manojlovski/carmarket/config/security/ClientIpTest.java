package com.manojlovski.carmarket.config.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpTest {

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.9");
        request.addHeader("X-Forwarded-For", "1.2.3.4, 198.51.100.7");
        request.addHeader("CF-Connecting-IP", "192.0.2.44");
        return request;
    }

    @Test
    void withoutASettingNoHeaderIsBelieved() {
        assertThat(new ClientIp("").of(request())).isEqualTo("203.0.113.9");
    }

    // The first address in X-Forwarded-For is whatever the visitor sent; the last is what the proxy saw
    @Test
    void forwardedForUsesTheAddressTheProxyAdded() {
        assertThat(new ClientIp("X-Forwarded-For").of(request())).isEqualTo("198.51.100.7");
    }

    @Test
    void anotherHeaderIsTakenAsItIs() {
        assertThat(new ClientIp("CF-Connecting-IP").of(request())).isEqualTo("192.0.2.44");
    }

    @Test
    void aMissingHeaderFallsBackToTheConnection() {
        assertThat(new ClientIp("True-Client-IP").of(request())).isEqualTo("203.0.113.9");
    }
}
