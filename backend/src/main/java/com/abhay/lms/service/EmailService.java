package com.abhay.lms.service;

import com.abhay.lms.entity.auth.InvitationEntity;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final String mailHost;
    private final String mailFrom;
    private final String frontendUrl;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.mail.from:Xebia Academy <noreply@xebia.com>}") String mailFrom,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl
    ) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.mailHost = mailHost != null ? mailHost.trim() : "";
        this.mailFrom = mailFrom;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
    }

    public boolean sendInvitationEmail(InvitationEntity invitation, String rawToken) {
        String inviteUrl = frontendUrl + "/accept-invitation?token=" + rawToken;
        String formattedExpiry = invitation.getExpiresAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' HH:mm 'UTC'"));

        if (mailSender == null || mailHost.isEmpty()) {
            System.out.println("=================================================================");
            System.out.println("[EmailService - Dev Mode] SMTP not configured; invitation logged:");
            System.out.println("  To:      " + invitation.getFullName() + " <" + invitation.getEmail() + ">");
            System.out.println("  Role:    " + invitation.getRole() + " | Portal: " + invitation.getAssignedPortal());
            System.out.println("  Expires: " + formattedExpiry);
            System.out.println("  Link:    " + inviteUrl);
            System.out.println("=================================================================");
            return false;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(invitation.getEmail());
            helper.setSubject("You're invited to Xebia Academy LMS — " + invitation.getRole() + " Access");
            helper.setText(buildInvitationHtml(invitation, inviteUrl, formattedExpiry), true);
            mailSender.send(message);
            return true;
        } catch (Exception e) {
            System.err.println("[EmailService] Failed to send email to " + invitation.getEmail() + ": " + e.getMessage());
            System.out.println("[EmailService] Fallback invitation link: " + inviteUrl);
            return false;
        }
    }

    private String buildInvitationHtml(InvitationEntity inv, String inviteUrl, String expiryText) {
        String portalLabel = switch (inv.getAssignedPortal()) {
            case ADMIN -> "Admin Dashboard";
            case TEACHER -> "Teacher Portal";
            case STUDENT -> "Student Portal";
        };
        return """
            <!DOCTYPE html>
            <html>
            <body style="margin:0;padding:0;background-color:#F8F9FC;font-family:'Inter',Arial,sans-serif;color:#171717;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:36px 16px;">
                <tr>
                  <td align="center">
                    <table width="580" cellpadding="0" cellspacing="0" style="background:#FFFFFF;border:1px solid #E5E7EB;border-radius:16px;overflow:hidden;">
                      <tr>
                        <td style="background:linear-gradient(135deg,#86198F 0%%,#701478 100%%);padding:28px 32px;color:#FFFFFF;">
                          <div style="font-size:20px;font-weight:800;letter-spacing:-0.02em;">
                            xebia <span style="color:#FF6B00;">academy</span>
                          </div>
                          <div style="font-size:11px;text-transform:uppercase;letter-spacing:0.12em;opacity:0.85;margin-top:4px;">
                            Enterprise Learning Portal Invitation
                          </div>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:32px;">
                          <h1 style="margin:0 0 12px 0;font-size:22px;font-weight:800;color:#171717;">
                            Hello %s,
                          </h1>
                          <p style="margin:0 0 20px 0;font-size:14px;line-height:1.65;color:#555555;">
                            You have been invited by an administrator to join the <strong>Xebia Academy LMS</strong> using your verified Google account.
                          </p>
                          <table width="100%%" cellpadding="0" cellspacing="0" style="background:#F8F9FC;border:1px solid #E5E7EB;border-radius:12px;padding:16px;margin-bottom:24px;">
                            <tr>
                              <td style="padding:6px 12px;font-size:12px;color:#555555;">Assigned Role</td>
                              <td style="padding:6px 12px;font-size:13px;font-weight:700;color:#86198F;text-align:right;">%s</td>
                            </tr>
                            <tr>
                              <td style="padding:6px 12px;font-size:12px;color:#555555;">Assigned Portal</td>
                              <td style="padding:6px 12px;font-size:13px;font-weight:700;color:#171717;text-align:right;">%s</td>
                            </tr>
                            <tr>
                              <td style="padding:6px 12px;font-size:12px;color:#555555;">Invitation Expires</td>
                              <td style="padding:6px 12px;font-size:12px;font-weight:600;color:#555555;text-align:right;">%s</td>
                            </tr>
                          </table>
                          <div style="text-align:center;margin:28px 0;">
                            <a href="%s" style="display:inline-block;background:#FF6B00;color:#FFFFFF;text-decoration:none;font-size:14px;font-weight:700;padding:14px 32px;border-radius:9999px;">
                              Accept Invitation &amp; Sign In with Google
                            </a>
                          </div>
                          <p style="margin:20px 0 0 0;font-size:12px;line-height:1.6;color:#555555;">
                            This invitation link is single-use and bound to <strong>%s</strong>. If you did not expect this invitation, you can safely ignore this email.
                          </p>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """.formatted(
                escapeHtml(inv.getFullName()),
                inv.getRole().name(),
                portalLabel,
                expiryText,
                inviteUrl,
                escapeHtml(inv.getEmail())
        );
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
