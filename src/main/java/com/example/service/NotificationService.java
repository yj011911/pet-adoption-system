package com.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.mapper.NotificationMapper;
import com.example.mapper.UserMapper;
import com.example.model.Notification;
import com.example.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private NotificationMapper notificationMapper;

    @Autowired
    private UserMapper userMapper;

    /**
     * 通知落库（持久化），返回带 ID 的实体；插入失败不影响实时推送
     */
    private Notification persist(String username, String type, String title, String message, Integer refId) {
        Notification n = new Notification();
        n.setUsername(username);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRefId(refId);
        n.setIsRead(0);
        n.setCreateTime(LocalDateTime.now());
        try {
            notificationMapper.insert(n);
        } catch (Exception e) {
            // 落库失败不阻断实时推送
        }
        return n;
    }

    /**
     * 构造 WebSocket 推送的通知消息体
     */
    private Map<String, Object> buildPayload(Notification n) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("id", n.getId());
        notification.put("type", n.getType());
        notification.put("title", n.getTitle());
        notification.put("message", n.getMessage());
        notification.put("refId", n.getRefId());
        notification.put("time", n.getCreateTime() != null ? n.getCreateTime().toString() : LocalDateTime.now().toString());
        return notification;
    }

    /**
     * 发送领养申请通知（给所有管理员，逐个落库）
     */
    public void notifyNewAdoption(String applicant, String petName, Integer adoptionId) {
        String title = "新的领养申请";
        String message = "用户 " + applicant + " 申请领养「" + petName + "」";
        try {
            List<User> admins = userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getRole, 1));
            for (User admin : admins) {
                persist(admin.getUsername(), "NEW_ADOPTION", title, message, adoptionId);
            }
        } catch (Exception e) {
            // 落库失败不阻断实时推送
        }

        Map<String, Object> notification = new HashMap<>();
        notification.put("type", "NEW_ADOPTION");
        notification.put("title", title);
        notification.put("message", message);
        notification.put("adoptionId", adoptionId);
        notification.put("refId", adoptionId);
        notification.put("time", LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/admin/notifications", notification);
    }

    /**
     * 发送新看宠预约通知（给所有管理员，逐个落库）
     */
    public void notifyNewAppointment(String applicant, String petName, Integer appointmentId) {
        String title = "新的看宠预约";
        String message = "用户 " + applicant + " 预约到店看「" + petName + "」";
        try {
            List<User> admins = userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getRole, 1));
            for (User admin : admins) {
                persist(admin.getUsername(), "NEW_APPOINTMENT", title, message, appointmentId);
            }
        } catch (Exception e) {
            // 落库失败不阻断实时推送
        }

        Map<String, Object> notification = new HashMap<>();
        notification.put("type", "NEW_APPOINTMENT");
        notification.put("title", title);
        notification.put("message", message);
        notification.put("refId", appointmentId);
        notification.put("time", LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/admin/notifications", notification);
    }

    /**
     * 发送预约处理结果通知（给预约人）
     */
    public void notifyAppointmentReview(String username, String petName, Integer status, Integer appointmentId) {
        Notification n = persist(username, "APPOINTMENT_REVIEW",
                status == 1 ? "看宠预约已确认" : "看宠预约已拒绝",
                "您预约看「" + petName + "」的申请已" + (status == 1 ? "确认，欢迎按时到店" : "被拒绝"), appointmentId);

        Map<String, Object> notification = buildPayload(n);
        notification.put("status", status);
        messagingTemplate.convertAndSend("/topic/user/" + username + "/notifications", notification);
    }

    /**
     * 发送领养审核结果通知（给用户）
     */
    public void notifyAdoptionReview(String username, String petName, Integer status, Integer adoptionId) {
        Notification n = persist(username, "ADOPTION_REVIEW",
                status == 1 ? "领养申请已通过" : "领养申请已拒绝",
                "您对「" + petName + "」的领养申请已" + (status == 1 ? "通过" : "被拒绝"), adoptionId);

        Map<String, Object> notification = buildPayload(n);
        notification.put("adoptionId", adoptionId);
        notification.put("status", status);
        messagingTemplate.convertAndSend("/topic/user/" + username + "/notifications", notification);
    }

    /**
     * 发送帖子新评论通知（给帖子作者）
     */
    public void notifyPostComment(String author, String commenter, Integer postId) {
        Notification n = persist(author, "POST_COMMENT", "收到新评论",
                "用户 " + commenter + " 评论了你的帖子", postId);

        Map<String, Object> notification = buildPayload(n);
        notification.put("postId", postId);
        messagingTemplate.convertAndSend("/topic/user/" + author + "/notifications", notification);
    }

    /**
     * 发送评论 @提醒通知（给被@的用户）
     */
    public void notifyPostMention(String mentioned, String mentioner, Integer postId) {
        Notification n = persist(mentioned, "POST_MENTION", "有人@了你",
                "用户 " + mentioner + " 在评论中提到了你", postId);

        Map<String, Object> notification = buildPayload(n);
        notification.put("postId", postId);
        messagingTemplate.convertAndSend("/topic/user/" + mentioned + "/notifications", notification);
    }

    /**
     * 发送体检到期提醒通知（给领养人）
     */
    public void notifyCheckupDue(String username, String petName, String checkupType, String nextDate) {
        Notification n = persist(username, "CHECKUP_DUE", "宠物体检提醒",
                "您领养的「" + petName + "」有一项体检已到期：" + checkupType + "（计划日期 " + nextDate + "）", null);

        messagingTemplate.convertAndSend("/topic/user/" + username + "/notifications", buildPayload(n));
    }

    /**
     * 发送宠物新留言通知（给领养人）
     */
    public void notifyPetComment(String adopter, String commenter, String petName, Integer petId) {
        Notification n = persist(adopter, "PET_COMMENT", "宠物收到新留言",
                "用户 " + commenter + " 在您领养的「" + petName + "」下留言了", petId);

        Map<String, Object> notification = buildPayload(n);
        notification.put("petId", petId);
        messagingTemplate.convertAndSend("/topic/user/" + adopter + "/notifications", notification);
    }

    /**
     * 发送新公告通知（所有用户逐个落库并推送，保证离线用户也能收到）
     */
    public void notifyAnnouncement(String title, Integer announcementId) {
        List<User> users = userMapper.selectList(null);
        for (User user : users) {
            Notification n = persist(user.getUsername(), "ANNOUNCEMENT", "新公告发布", title, announcementId);

            Map<String, Object> notification = buildPayload(n);
            notification.put("announcementId", announcementId);
            messagingTemplate.convertAndSend("/topic/user/" + user.getUsername() + "/notifications", notification);
        }
    }

    /**
     * 发送收藏宠物状态变化通知（给收藏者）
     */
    public void notifyFavoritePetStatus(String username, String petName, Integer petId, String statusText) {
        Notification n = persist(username, "FAVORITE_UPDATE", "收藏宠物动态",
                "您收藏的「" + petName + "」" + statusText, petId);

        Map<String, Object> notification = buildPayload(n);
        notification.put("petId", petId);
        messagingTemplate.convertAndSend("/topic/user/" + username + "/notifications", notification);
    }
}
