package com.example.service;

import com.aliyun.dypnsapi20170525.Client;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponse;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * 短信验证码服务。
 * 使用 TeaSDK 对接阿里云号码认证服务（dypnsapi），支持多场景模板。
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);
    private static final String CODE_PREFIX = "sms:code:";
    private static final int CODE_TTL_MINUTES = 5;
    private static final int SEND_COOLDOWN_SECONDS = 60;

    /**
     * 短信场景枚举，每个场景对应一个独立的模板编号和 Redis key 前缀。
     */
    public enum Scene {
        LOGIN("login"),
        CHANGE_PHONE("change_phone"),
        RESET_PASSWORD("reset_password"),
        BIND_PHONE("bind_phone"),
        VERIFY_PHONE("verify_phone");

        private final String key;

        Scene(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }
    }

    @Value("${aliyun.sms.access-key-id}")
    private String accessKeyId;

    @Value("${aliyun.sms.access-key-secret}")
    private String accessKeySecret;

    @Value("${aliyun.sms.endpoint}")
    private String endpoint;

    @Value("${aliyun.sms.sign-name}")
    private String signName;

    @Value("${aliyun.sms.template-login}")
    private String templateLogin;

    @Value("${aliyun.sms.template-change-phone}")
    private String templateChangePhone;

    @Value("${aliyun.sms.template-reset-password}")
    private String templateResetPassword;

    @Value("${aliyun.sms.template-bind-phone}")
    private String templateBindPhone;

    @Value("${aliyun.sms.template-verify-phone}")
    private String templateVerifyPhone;

    private final RedisTemplate<String, Object> redisTemplate;
    private final Random random = new Random();

    public SmsService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 发送结果：区分“冷却中”与“发送失败”，便于调用方给出准确提示。
     */
    public enum SendResult {
        SUCCESS,   // 发送成功
        COOLDOWN,  // 60秒冷却期内重复请求
        FAILED     // 阿里云拒绝或调用异常
    }

    /**
     * 发送验证码（默认登录场景，向后兼容）。
     */
    public boolean sendVerificationCode(String phone) {
        return sendVerificationCode(phone, Scene.LOGIN) == SendResult.SUCCESS;
    }

    /**
     * 按场景发送验证码。
     *
     * @param phone 手机号
     * @param scene 短信场景
     * @return 发送结果（成功/冷却中/失败）
     */
    public SendResult sendVerificationCode(String phone, Scene scene) {
        String cooldownKey = buildCooldownKey(phone, scene);
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey))) {
            log.warn("短信发送冷却中: phone={}, scene={}", phone, scene);
            return SendResult.COOLDOWN;
        }

        String code = generateCode();
        String templateCode = getTemplateCode(scene);

        try {
            Client client = createClient();
            SendSmsVerifyCodeRequest request = new SendSmsVerifyCodeRequest()
                    .setPhoneNumber(phone)
                    .setSignName(signName)
                    .setTemplateCode(templateCode)
                    .setTemplateParam("{\"code\":\"" + code + "\",\"min\":\"" + CODE_TTL_MINUTES + "\"}");

            RuntimeOptions runtime = new RuntimeOptions();
            SendSmsVerifyCodeResponse response = client.sendSmsVerifyCodeWithOptions(request, runtime);

            if ("OK".equals(response.getBody().getCode())) {
                String bizId = response.getBody().getModel() != null
                        ? response.getBody().getModel().getBizId() : "N/A";

                String codeKey = buildCodeKey(phone, scene);
                redisTemplate.opsForValue().set(codeKey, code, CODE_TTL_MINUTES, TimeUnit.MINUTES);
                redisTemplate.opsForValue().set(cooldownKey, "1", SEND_COOLDOWN_SECONDS, TimeUnit.SECONDS);

                log.info("短信验证码已发送: phone={}, scene={}, bizId={}", phone, scene, bizId);
                return SendResult.SUCCESS;
            } else {
                log.error("短信发送失败: phone={}, scene={}, code={}, message={}",
                        phone, scene, response.getBody().getCode(), response.getBody().getMessage());
                // 阿里云侧频控（同号码短时间多次请求）本质也是“过于频繁”
                if ("biz.FREQUENCY".equals(response.getBody().getCode())) {
                    return SendResult.COOLDOWN;
                }
                return SendResult.FAILED;
            }
        } catch (Exception e) {
            log.error("短信发送异常: phone={}, scene={}", phone, scene, e);
            return SendResult.FAILED;
        }
    }

    /**
     * 验证码校验（默认登录场景，向后兼容）。
     */
    public boolean verifyCode(String phone, String code) {
        return verifyCode(phone, code, Scene.LOGIN);
    }

    /**
     * 按场景校验验证码，校验成功后自动删除。
     *
     * @param phone 手机号
     * @param code  用户输入的验证码
     * @param scene 短信场景
     * @return 是否验证成功
     */
    public boolean verifyCode(String phone, String code, Scene scene) {
        String codeKey = buildCodeKey(phone, scene);
        Object stored = redisTemplate.opsForValue().get(codeKey);

        if (stored == null) {
            return false;
        }

        if (stored.toString().equals(code)) {
            redisTemplate.delete(codeKey);
            return true;
        }

        return false;
    }

    // ==================== 私有工具方法 ====================

    private String getTemplateCode(Scene scene) {
        return switch (scene) {
            case LOGIN -> templateLogin;
            case CHANGE_PHONE -> templateChangePhone;
            case RESET_PASSWORD -> templateResetPassword;
            case BIND_PHONE -> templateBindPhone;
            case VERIFY_PHONE -> templateVerifyPhone;
        };
    }

    private String buildCodeKey(String phone, Scene scene) {
        return CODE_PREFIX + scene.getKey() + ":" + phone;
    }

    private String buildCooldownKey(String phone, Scene scene) {
        return CODE_PREFIX + scene.getKey() + ":" + phone + ":cooldown";
    }

    private Client createClient() throws Exception {
        Config config = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret);
        config.endpoint = endpoint;
        return new Client(config);
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
