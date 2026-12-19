package com.scholarmate.notifications;

import com.scholarmate.entity.Notification;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** Plain emails: a heading, the message, one button, and how to turn them off. */
@Component
public class EmailTemplates {

    private final String frontendUrl;

    public EmailTemplates(@Value("${app.frontend-url}") String frontendUrl) {
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    public record Email(String subject, String html, String text) {
    }

    public Email render(Notification n, String recipientName) {
        String link = frontendUrl + (n.getLink() == null ? "/notifications" : n.getLink());
        String settings = frontendUrl + "/settings";
        String name = recipientName == null || recipientName.isBlank() ? "there" : recipientName.split("\\s+")[0];
        String html = """
                <!DOCTYPE html>
                <html><body style="margin:0;background:#fff5ef;font-family:Arial,Helvetica,sans-serif;color:#2b2224">
                <div style="max-width:520px;margin:0 auto;padding:28px 22px">
                <p style="font-size:18px;font-weight:bold;color:#801827;margin:0 0 18px">ScholarMate</p>
                <div style="background:#ffffff;border-radius:10px;padding:22px">
                <p style="margin:0 0 6px">Hi %s,</p>
                <h1 style="font-size:19px;margin:0 0 10px">%s</h1>
                <p style="font-size:14px;line-height:1.5;margin:0 0 20px">%s</p>
                <a href="%s" style="display:inline-block;background:#801827;color:#ffffff;text-decoration:none;padding:10px 18px;border-radius:7px;font-weight:bold">Open ScholarMate</a>
                </div>
                <p style="font-size:12px;color:#6b6264;margin:18px 0 0">You get these emails because of your ScholarMate settings. <a href="%s" style="color:#801827">Change what we email you</a>.</p>
                </div></body></html>
                """.formatted(HtmlUtils.htmlEscape(name), HtmlUtils.htmlEscape(n.getTitle()),
                HtmlUtils.htmlEscape(n.getBody()), HtmlUtils.htmlEscape(link), HtmlUtils.htmlEscape(settings));
        String text = "Hi " + name + ",\n\n" + n.getTitle() + "\n\n" + n.getBody() + "\n\nOpen ScholarMate: " + link
                + "\n\nChange what we email you: " + settings + "\n";
        return new Email(n.getTitle(), html, text);
    }
}
