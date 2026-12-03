package com.manojlovski.carmarket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;


@EnableJpaAuditing
// Emails are sent in the background (EmailEventListener), and unconfirmed accounts are deleted on a timer
// (UnverifiedAccountCleanup)
@EnableAsync
@EnableScheduling
@SpringBootApplication
public class CarMarketApplication {

    public static void main(String[] args) {
        SpringApplication.run(CarMarketApplication.class, args);
    }


}
