package com.manojlovski.carmarket.email;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.List;

// The words of each email, in Macedonian or English, as plain text and as simple HTML without pictures (which
// mail apps often block anyway). The button is a link, so it works everywhere; its address is also written out
// for mail apps that show no buttons.
@Component
@RequiredArgsConstructor
public class EmailTemplates {

    private final EmailLinks links;

    public EmailMessage render(EmailEvent event) {
        boolean mk = "mk".equals(event.language());
        return switch (event.kind()) {
            case VERIFY_EMAIL -> build(event, mk,
                    mk ? "Потврди ја е-поштата за Car Market" : "Confirm your email for Car Market",
                    mk ? "Потврди ја е-поштата за да можеш да објавуваш огласи на Car Market."
                            : "Confirm your email so you can list cars on Car Market.",
                    mk ? "Потврди ја е-поштата" : "Confirm my email",
                    links.verifyEmail(event.token()),
                    // True for a link sent again later as well: the account, and the link with it, ends 2 hours
                    // after signing up
                    List.of(mk ? "Потврди ја во рок од 2 часа од регистрацијата. Инаку сметката ќе биде избришана, а со неа и линкот."
                                    : "Confirm it within 2 hours of signing up. Otherwise the account will be deleted, and this link with it.",
                            mk ? "Ако не си ти, игнорирај ја пораката." : "If this wasn't you, ignore this email."));
            case RESET_PASSWORD -> build(event, mk,
                    mk ? "Нова лозинка за Car Market" : "Choose a new Car Market password",
                    mk ? "Некој побара нова лозинка за твојата сметка на Car Market. Избери нова преку линкот подолу."
                            : "Someone asked for a new password for your Car Market account. Choose a new one with the link below.",
                    mk ? "Избери нова лозинка" : "Choose a new password",
                    links.resetPassword(event.token()),
                    List.of(mk ? "Линкот важи 1 час." : "The link works for 1 hour.",
                            mk ? "Ако не си ти, игнорирај ја пораката. Лозинката не е сменета."
                                    : "If this wasn't you, ignore this email. Your password hasn't been changed."));
            case PASSWORD_CHANGED -> build(event, mk,
                    mk ? "Лозинката на Car Market е сменета" : "Your Car Market password was changed",
                    mk ? "Лозинката на твојата сметка на Car Market штотуку е сменета."
                            : "The password of your Car Market account was just changed.",
                    mk ? "Заборавена лозинка" : "Forgot password",
                    links.forgotPassword(),
                    List.of(mk ? "Ако не си ти, веднаш користи „Заборавена лозинка“ за да избереш нова."
                            : "If this wasn't you, use \"Forgot password\" right away to choose a new one."));
        };
    }

    private static EmailMessage build(EmailEvent event, boolean mk, String subject, String intro, String button,
                                      String link, List<String> notes) {
        String greeting = (mk ? "Здраво " : "Hi ") + event.username() + ",";
        String fallback = mk ? "Ако копчето не работи, копирај ја оваа адреса во прелистувачот:"
                : "If the button doesn't work, copy this address into your browser:";

        StringBuilder text = new StringBuilder()
                .append(greeting).append("\n\n")
                .append(intro).append("\n\n")
                .append(button).append(": ").append(link).append("\n\n");
        notes.forEach(note -> text.append(note).append("\n\n"));
        text.append("Car Market\n");

        String safeLink = HtmlUtils.htmlEscape(link);
        StringBuilder html = new StringBuilder()
                .append("<!DOCTYPE html><html lang=\"").append(mk ? "mk" : "en").append("\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><title>")
                .append(HtmlUtils.htmlEscape(subject)).append("</title></head>")
                .append("<body style=\"margin:0;padding:24px 12px;background:#f4f1ee;font-family:Arial,Helvetica,sans-serif;color:#1f140d;\">")
                .append("<div style=\"max-width:520px;margin:0 auto;padding:28px 24px;background:#ffffff;border-radius:12px;\">")
                .append("<p style=\"margin:0 0 20px;font-size:20px;font-weight:bold;\">Car <span style=\"color:#c2410c;\">Market</span></p>")
                .append(paragraph(greeting, 16, "#1f140d"))
                .append(paragraph(intro, 16, "#1f140d"))
                .append("<p style=\"margin:24px 0;\"><a href=\"").append(safeLink)
                .append("\" style=\"display:inline-block;padding:12px 22px;background:#c2410c;color:#ffffff;font-weight:bold;")
                .append("text-decoration:none;border-radius:8px;\">").append(HtmlUtils.htmlEscape(button)).append("</a></p>");
        notes.forEach(note -> html.append(paragraph(note, 14, "#6e5a4c")));
        html.append("<p style=\"margin:20px 0 0;font-size:12px;line-height:1.5;color:#6e5a4c;\">")
                .append(HtmlUtils.htmlEscape(fallback)).append("<br><a href=\"").append(safeLink)
                .append("\" style=\"color:#c2410c;word-break:break-all;\">").append(safeLink).append("</a></p>")
                .append("</div></body></html>");

        return new EmailMessage(event.to(), subject, text.toString(), html.toString());
    }

    private static String paragraph(String words, int size, String color) {
        return "<p style=\"margin:0 0 12px;font-size:" + size + "px;line-height:1.5;color:" + color + ";\">"
                + HtmlUtils.htmlEscape(words) + "</p>";
    }
}
