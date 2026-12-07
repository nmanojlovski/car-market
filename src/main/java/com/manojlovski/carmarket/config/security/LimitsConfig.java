package com.manojlovski.carmarket.config.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(Limits.class)
public class LimitsConfig {

    // The limits read the time from here, so the tests can move it forward instead of waiting 15 minutes
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
