package com.example.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.mapper.AdoptionMapper;
import com.example.mapper.HealthCheckupMapper;
import com.example.mapper.PetMapper;
import com.example.mapper.UserMapper;
import com.example.model.Adoption;
import com.example.model.Pet;
import com.example.service.EmailService;
import com.example.service.NotificationService;
import com.example.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.example.model.HealthCheckup;
import com.example.model.User;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class HealthReminderScheduler {

    private final HealthCheckupMapper healthCheckupMapper;
    private final EmailService emailService;
    private final UserService userService;
    private final PetMapper petMapper;
    private final AdoptionMapper adoptionMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    @Scheduled(cron = "0 0 9 * * ?")
    public void sendCheckupReminders() {
        List<HealthCheckup> dueList = healthCheckupMapper.selectDueReminders();
        if (dueList.isEmpty()) return;

        // Get admin emails
        List<User> admins = userService.getAdminUsers();

        for (HealthCheckup checkup : dueList) {
            // 查询真实宠物名（宠物可能已被删除，回退为 Pet#id）
            Pet pet = petMapper.selectById(checkup.getPetId());
            String petName = (pet != null) ? pet.getName() : "Pet#" + checkup.getPetId();

            String subject = "宠物体检提醒";
            String content = buildReminderContent(petName, checkup);

            for (User admin : admins) {
                if (admin.getEmail() != null && !admin.getEmail().isEmpty()) {
                    try {
                        emailService.sendHtmlMail(admin.getEmail(), subject, content);
                    } catch (Exception e) {
                        log.warn("发送体检提醒邮件失败: {}", e.getMessage());
                    }
                }
            }

            // 同步提醒领养人（领养已通过的用户）
            notifyAdopter(checkup, petName, subject, content);

            healthCheckupMapper.markReminderSent(checkup.getId());
        }

        log.info("发送了 {} 条体检提醒", dueList.size());
    }

    /**
     * 若宠物已被成功领养，向领养人发送邮件和站内 WebSocket 提醒
     */
    private void notifyAdopter(HealthCheckup checkup, String petName, String subject, String content) {
        try {
            Adoption adoption = adoptionMapper.selectOne(
                new LambdaQueryWrapper<Adoption>()
                    .eq(Adoption::getPetId, checkup.getPetId())
                    .eq(Adoption::getStatus, 1)
                    .orderByDesc(Adoption::getReviewTime)
                    .last("LIMIT 1")
            );
            if (adoption == null) return;

            String adopterUsername = adoption.getApplicantUsername();

            // 站内 WebSocket 通知
            notificationService.notifyCheckupDue(adopterUsername, petName,
                checkup.getCheckupType(), String.valueOf(checkup.getNextDate()));

            // 邮件通知
            User adopter = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, adopterUsername)
            );
            if (adopter != null && adopter.getEmail() != null && !adopter.getEmail().isEmpty()) {
                emailService.sendHtmlMail(adopter.getEmail(), subject, content);
            }
        } catch (Exception e) {
            log.warn("向领养人发送体检提醒失败: {}", e.getMessage());
        }
    }

    /**
     * 构建体检提醒邮件内容（使用真实宠物名）
     */
    private String buildReminderContent(String petName, HealthCheckup checkup) {
        return String.format(
            "<div style='font-family:Arial,sans-serif;padding:20px'>" +
            "<h2 style='color:#4a90d9'>宠物体检提醒</h2>" +
            "<p>宠物 <strong>%s</strong> 的体检已到期：</p>" +
            "<ul>" +
            "<li>体检类型：%s</li>" +
            "<li>计划日期：%s</li>" +
            "</ul>" +
            "<p>请尽快安排体检。</p>" +
            "</div>",
            petName,
            checkup.getCheckupType(),
            checkup.getNextDate()
        );
    }
}
