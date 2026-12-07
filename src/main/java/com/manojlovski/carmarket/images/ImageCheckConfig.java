package com.manojlovski.carmarket.images;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class ImageCheckConfig {

    // On when OPENAI_API_KEY is set; without it every picture counts as fine
    @Bean
    public ImageCheck imageCheck(@Value("${app.photo-check.openai-api-key:}") String apiKey,
                                 @Value("${app.photo-check.openai-url}") String url,
                                 @Value("${app.photo-check.refuse-score}") double refuseScore,
                                 @Value("${app.photo-check.review-score}") double reviewScore) {
        if (apiKey.isBlank()) {
            log.info("The photo check is off (no OPENAI_API_KEY)");
            return (image, contentType) -> ImageCheck.Result.FINE;
        }
        log.info("The photo check is on: refused from {}, sent to the admins from {}", refuseScore, reviewScore);
        return new OpenAiImageCheck(url, apiKey, refuseScore, reviewScore);
    }
}
