package com.manojlovski.carmarket.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Sends each email after the change behind it is saved, and in the background: a slow or broken mail server
// never holds up or fails a sign-up or a password request. A failed email is only logged; the user can ask
// for another one.
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailEventListener {

    private final EmailTemplates templates;
    private final EmailSender emailSender;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void send(EmailEvent event) {
        try {
            emailSender.send(templates.render(event));
        } catch (RuntimeException e) {
            log.error("Could not send the {} email for {}: {}", event.kind(), event.username(), e.getMessage(), e);
        }
    }
}
