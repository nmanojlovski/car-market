package com.manojlovski.carmarket.email;

// Sends an email: through SMTP when a mail password is set, otherwise only into the log (see EmailConfig)
public interface EmailSender {

    void send(EmailMessage message);
}
