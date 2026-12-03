package com.manojlovski.carmarket.email;

import lombok.extern.slf4j.Slf4j;

// Used when no mail password is set: locally and in the tests. Each email is written to the log instead of
// being sent, so you can open its link from there, and the tests read the links the same way.
@Slf4j
public class LoggingEmailSender implements EmailSender {

    @Override
    public void send(EmailMessage message) {
        log.info("Email to {} (not sent, no MAIL_PASSWORD): {}\n{}", message.to(), message.subject(), message.text());
    }
}
