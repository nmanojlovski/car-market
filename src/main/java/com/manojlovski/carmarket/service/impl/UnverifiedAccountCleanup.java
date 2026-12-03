package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.model.enums.EmailTokenPurpose;
import com.manojlovski.carmarket.model.enums.Role;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.EmailTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

// Every 10 minutes: deletes accounts whose email wasn't confirmed within 2 hours of signing up, so nobody can
// hold on to someone else's email for long, and the email links older than 7 days (kept until then because
// they count towards the 5 emails a day).
@Slf4j
@Component
@RequiredArgsConstructor
public class UnverifiedAccountCleanup {

    // The same as how long the "confirm your email" link works
    static final Duration KEEP_UNVERIFIED = EmailTokenPurpose.VERIFY_EMAIL.validFor();
    static final Duration KEEP_LINKS = Duration.ofDays(7);

    private final AccountRepository accountRepository;
    private final EmailTokenRepository emailTokenRepository;

    @Scheduled(fixedDelayString = "PT10M", initialDelayString = "PT1M")
    @Transactional
    public void deleteExpired() {
        Instant now = Instant.now();
        int accounts = accountRepository.deleteUnverifiedCreatedBefore(now.minus(KEEP_UNVERIFIED), Role.ADMIN);
        int links = emailTokenRepository.deleteCreatedBefore(now.minus(KEEP_LINKS));
        if (accounts > 0 || links > 0) {
            log.info("deleted {} accounts whose email wasn't confirmed within 2 hours, and {} old email links",
                    accounts, links);
        }
    }
}
