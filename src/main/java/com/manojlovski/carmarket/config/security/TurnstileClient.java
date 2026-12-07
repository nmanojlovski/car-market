package com.manojlovski.carmarket.config.security;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;

// Asks Cloudflare whether the answer a visitor's browser got from the Turnstile widget is real (see HumanCheck).
// Throws RestClientException when Cloudflare can't be reached or answers with an error.
@Component
public class TurnstileClient {

    private static final String VERIFY_URL = "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    private record Result(boolean success, @JsonProperty("error-codes") List<String> errorCodes) {
    }

    private final RestClient restClient;

    public TurnstileClient(RestClient.Builder builder) {
        // Someone is waiting on the sign-up form: give up after a few seconds rather than hang
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        restClient = builder.requestFactory(requestFactory).build();
    }

    public boolean verify(String secretKey, String token, String ip) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", secretKey);
        form.add("response", token);
        form.add("remoteip", ip);
        Result result = restClient.post()
                .uri(VERIFY_URL)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Result.class);
        return result != null && result.success();
    }
}
