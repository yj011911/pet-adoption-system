package com.example.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 邮件发送服务。
 * 开发环境使用 Mailhog（localhost:1025），Web UI 在 http://localhost:8025。
 * 生产环境修改 application.properties 中的 spring.mail.* 为真实 SMTP 即可。
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Value("${app.mail.from:宠物管理系统 <noreply@pet-system.local>}")
    private String from;

    /**
     * 发送 HTML 邮件（异步，不阻塞主流程）
     */
    @Async
    public void sendHtmlMail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("邮件已发送 → {} : {}", to, subject);
        } catch (MessagingException e) {
            log.error("邮件发送失败 → {} : {} — {}", to, subject, e.getMessage());
        }
    }

    /**
     * 发送纯文本邮件（异步）
     */
    @Async
    public void sendTextMail(String to, String subject, String text) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(text, false);

            mailSender.send(message);
            log.info("邮件已发送 → {} : {}", to, subject);
        } catch (MessagingException e) {
            log.error("邮件发送失败 → {} : {} — {}", to, subject, e.getMessage());
        }
    }

    // ==================== 业务邮件模板 ====================

    /** 注册欢迎邮件 */
    public String buildWelcomeEmail(String username) {
        return """
            <div style="max-width:600px;margin:0 auto;font-family:Arial,sans-serif;">
                <div style="background:#e07856;padding:24px;text-align:center;border-radius:12px 12px 0 0;">
                    <h1 style="color:#fff;margin:0;">🐾 欢迎加入宠物管理系统</h1>
                </div>
                <div style="background:#fff;padding:32px;border:1px solid #eee;border-top:none;border-radius:0 0 12px 12px;">
                    <p style="font-size:16px;color:#333;">亲爱的 <strong>%s</strong>：</p>
                    <p style="font-size:14px;color:#666;line-height:1.8;">
                        感谢您注册宠物管理系统！您可以浏览宠物、申请领养、收藏喜欢的宠物，还可以与其他爱宠人士交流。
                    </p>
                    <p style="font-size:14px;color:#666;line-height:1.8;">
                        如果您有任何问题，欢迎联系管理员。
                    </p>
                    <div style="margin-top:24px;padding:16px;background:#faf7f2;border-radius:8px;text-align:center;">
                        <p style="font-size:13px;color:#999;margin:0;">此邮件由系统自动发送，请勿回复</p>
                    </div>
                </div>
            </div>
            """.formatted(username);
    }

    /** 领养申请状态变更通知 */
    public String buildAdoptionStatusEmail(String username, String petName, int status) {
        String statusText = switch (status) {
            case 1 -> "审核通过 ✅";
            case 2 -> "未通过 ❌";
            default -> "处理中 ⏳";
        };
        String statusColor = status == 1 ? "#2e7d32" : status == 2 ? "#c62828" : "#856404";

        return """
            <div style="max-width:600px;margin:0 auto;font-family:Arial,sans-serif;">
                <div style="background:%s;padding:24px;text-align:center;border-radius:12px 12px 0 0;">
                    <h1 style="color:#fff;margin:0;">领养申请状态更新</h1>
                </div>
                <div style="background:#fff;padding:32px;border:1px solid #eee;border-top:none;border-radius:0 0 12px 12px;">
                    <p style="font-size:16px;color:#333;">亲爱的 <strong>%s</strong>：</p>
                    <p style="font-size:14px;color:#666;line-height:1.8;">
                        您对 <strong>%s</strong> 的领养申请状态已更新为：<strong style="color:%s;">%s</strong>
                    </p>
                    <p style="font-size:14px;color:#666;line-height:1.8;">
                        请登录系统查看详情。如有疑问请联系管理员。
                    </p>
                    <div style="margin-top:24px;padding:16px;background:#faf7f2;border-radius:8px;text-align:center;">
                        <p style="font-size:13px;color:#999;margin:0;">此邮件由系统自动发送，请勿回复</p>
                    </div>
                </div>
            </div>
            """.formatted(statusColor, username, petName, statusColor, statusText);
    }

    /** 密码重置通知 */
    public String buildPasswordResetEmail(String username) {
        return """
            <div style="max-width:600px;margin:0 auto;font-family:Arial,sans-serif;">
                <div style="background:#f59e0b;padding:24px;text-align:center;border-radius:12px 12px 0 0;">
                    <h1 style="color:#fff;margin:0;">🔑 密码已重置</h1>
                </div>
                <div style="background:#fff;padding:32px;border:1px solid #eee;border-top:none;border-radius:0 0 12px 12px;">
                    <p style="font-size:16px;color:#333;">亲爱的 <strong>%s</strong>：</p>
                    <p style="font-size:14px;color:#666;line-height:1.8;">
                        您的密码已被管理员重置为：<strong style="font-size:18px;color:#e07856;">123456</strong>
                    </p>
                    <p style="font-size:14px;color:#c62828;line-height:1.8;">
                        <strong>请尽快登录并修改密码！</strong>
                    </p>
                    <div style="margin-top:24px;padding:16px;background:#faf7f2;border-radius:8px;text-align:center;">
                        <p style="font-size:13px;color:#999;margin:0;">此邮件由系统自动发送，请勿回复</p>
                    </div>
                </div>
            </div>
            """.formatted(username);
    }

    /** 新公告通知 */
    public String buildAnnouncementEmail(String username, String title, String content) {
        String contentPreview = content.length() > 200 ? content.substring(0, 200) + "..." : content;
        return """
            <div style="max-width:600px;margin:0 auto;font-family:Arial,sans-serif;">
                <div style="background:#6366f1;padding:24px;text-align:center;border-radius:12px 12px 0 0;">
                    <h1 style="color:#fff;margin:0;">📢 系统新公告</h1>
                </div>
                <div style="background:#fff;padding:32px;border:1px solid #eee;border-top:none;border-radius:0 0 12px 12px;">
                    <p style="font-size:16px;color:#333;">%s：</p>
                    <h2 style="color:#333;margin:16px 0;">%s</h2>
                    <p style="font-size:14px;color:#666;line-height:1.8;">%s</p>
                    <p style="font-size:14px;color:#666;line-height:1.8;">
                        请登录系统查看完整公告内容。
                    </p>
                    <div style="margin-top:24px;padding:16px;background:#faf7f2;border-radius:8px;text-align:center;">
                        <p style="font-size:13px;color:#999;margin:0;">此邮件由系统自动发送，请勿回复</p>
                    </div>
                </div>
            </div>
            """.formatted(username, title, contentPreview);
    }
}
