package com.manojlovski.carmarket.email;

import com.manojlovski.carmarket.web.PublicUrl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.util.StringUtils;

@Slf4j
@Configuration
public class EmailConfig {

    // Real emails need the mail password (the Resend API key, from MAIL_PASSWORD) and the site's address, which
    // every link in them starts with. A missing address stops the app from starting rather than sending links
    // that lead nowhere. Without a password, emails only go to the log.
    @Bean
    public EmailSender emailSender(@Value("${spring.mail.password:}") String password,
                                   @Value("${app.mail-from}") String from,
                                   ObjectProvider<JavaMailSender> mailSender, PublicUrl publicUrl) {
        if (!StringUtils.hasText(password)) {
            // With the site's address set this is most likely a server where MAIL_PASSWORD was forgotten: nobody
            // gets their emails, and working links end up in the log
            if (publicUrl.configured().isPresent()) {
                log.warn("PUBLIC_URL is set but MAIL_PASSWORD isn't: emails are NOT sent, only written to the log");
            } else {
                log.info("No MAIL_PASSWORD set: emails are written to the log instead of being sent");
            }
            return new LoggingEmailSender();
        }
        if (publicUrl.configured().isEmpty()) {
            throw new IllegalStateException("MAIL_PASSWORD is set but PUBLIC_URL isn't. Emails link to the site, so set "
                    + "PUBLIC_URL to its address, for example https://mycars.mk");
        }
        return new SmtpEmailSender(mailSender.getObject(), from);
    }
}
