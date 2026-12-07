package com.manojlovski.carmarket.images;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// OpenAI's moderation (free; see the README's "Photo check"). Each picture is sent on its own, as a data URL, and
// each category is scored from 0 to 1. The worst score of the categories it scores for pictures decides.
@Slf4j
public class OpenAiImageCheck implements ImageCheck {

    static final String MODEL = "omni-moderation-latest";
    // The categories OpenAI scores for pictures; the others are for text
    static final List<String> CATEGORIES = List.of("sexual", "violence", "violence/graphic", "self-harm",
            "self-harm/intent", "self-harm/instructions");

    private final RestClient client;
    private final double refuseScore;
    private final double reviewScore;

    public OpenAiImageCheck(String url, String apiKey, double refuseScore, double reviewScore) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
        // A seller is waiting on the upload: past this, the photo goes on unchecked and the admins look at it
        requests.setReadTimeout(Duration.ofSeconds(15));
        this.client = RestClient.builder()
                .requestFactory(requests)
                .baseUrl(url)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();
        this.refuseScore = refuseScore;
        this.reviewScore = reviewScore;
    }

    @Override
    public Result check(byte[] image, String contentType) {
        String dataUrl = "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(image);
        Map<String, Object> body = Map.of("model", MODEL,
                "input", List.of(Map.of("type", "image_url", "image_url", Map.of("url", dataUrl))));
        JsonNode answer;
        try {
            answer = client.post().contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
        } catch (RestClientException e) {
            log.warn("the photo check didn't answer: {}", e.getMessage());
            return new Result(Verdict.NOT_CHECKED, "not checked: the check didn't answer");
        }
        JsonNode scores = answer == null ? null : answer.path("results").path(0).path("category_scores");
        if (scores == null || !scores.isObject()) {
            log.warn("the photo check gave no scores: {}", answer);
            return new Result(Verdict.NOT_CHECKED, "not checked: the check gave no scores");
        }

        String worst = null;
        double worstScore = 0;
        for (String category : CATEGORIES) {
            double score = scores.path(category).asDouble(0);
            if (worst == null || score > worstScore) {
                worst = category;
                worstScore = score;
            }
        }
        String what = worst + " " + String.format(Locale.ROOT, "%.2f", worstScore);
        if (worstScore >= refuseScore) {
            return new Result(Verdict.REFUSED, what);
        }
        if (worstScore >= reviewScore) {
            return new Result(Verdict.DOUBTFUL, what);
        }
        return Result.FINE;
    }
}
