package com.example.service;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.security.PasswordValidator;
import com.example.security.JwtUtil;
import com.example.mapper.UserMapper;
import com.example.service.SmsService.Scene;
import com.example.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService{

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private EmailService emailService;

    @Autowired
    private SmsService smsService;

    @Autowired
    private JwtBlacklistService jwtBlacklistService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    // 密码修改标记的保留时长：取 refresh token 有效期，覆盖所有存活 token
    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * 密码变更后强制所有设备下线：标记旧 token 全部失效 + 删除 refresh token
     */
    private void invalidateTokensAfterPasswordChange(String username) {
        try {
            jwtBlacklistService.markPasswordChanged(username, refreshExpiration);
            refreshTokenService.delete(username);
        } catch (Exception e) {
            // Redis 异常不阻断改密码主流程
        }
    }

    @Override
    public String login(String username, String password) {
        // 1. 根据用户名查询用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);

        // 2. 判断用户是否存在
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        // 3. 检查账号是否被禁用
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new RuntimeException("账号已被禁用，请联系管理员");
        }

        // 4. 验证密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("密码错误");
        }

        // 4. 生成 token
        return  jwtUtil.generateToken(user.getUsername(), user.getRole());
    }

    @Override
    public void register(String username, String password, String email, String phone){
        if (username == null || username.trim ().isEmpty()){
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (username.length() > 20) {
            throw new IllegalArgumentException("用户名长度不能超过20位");
        }

        // 邮箱校验
        if (email == null || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("请输入有效的邮箱地址");
        }

        // 手机号校验（可选，有填就校验格式）
        if (phone != null && !phone.trim().isEmpty() && !phone.matches("^1[3-9]\\d{9}$")) {
            throw new IllegalArgumentException("请输入有效的手机号");
        }

        // 密码复杂度校验
        String pwdError = PasswordValidator.validate(password);
        if (pwdError != null) {
            throw new IllegalArgumentException(pwdError);
        }

        // 检查用户名是否已存在
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        if(userMapper.selectCount ( wrapper ) > 0){
            throw new IllegalArgumentException("用户名已存在");
        }

        // 检查邮箱是否已被注册
        LambdaQueryWrapper<User> emailWrapper = new LambdaQueryWrapper<>();
        emailWrapper.eq(User::getEmail, email);
        if (userMapper.selectCount(emailWrapper) > 0) {
            throw new IllegalArgumentException("该邮箱已被注册");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(0);
        user.setEmail(email);
        if (phone != null && !phone.trim().isEmpty()) {
            user.setPhone(phone.trim());
        }
        userMapper.insert(user);

        // 发送欢迎邮件（异步，不阻塞注册流程）
        try {
            emailService.sendHtmlMail(email, "欢迎注册宠物管理系统 🐾",
                    emailService.buildWelcomeEmail(username));
        } catch (Exception e) {
            // 邮件发送失败不影响注册
        }
    }

    @Override
    public void changePassword(String username, String oldPassword, String newPassword) {
        // 密码复杂度校验
        String pwdError = PasswordValidator.validate(newPassword);
        if (pwdError != null) {
            throw new IllegalArgumentException(pwdError);
        }

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);

        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("旧密码不正确");
        }

        // 新密码不能与旧密码相同
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("新密码不能与旧密码相同");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);

        // 改密码后强制所有设备重新登录
        invalidateTokensAfterPasswordChange(username);
    }

    @Override
    public void adminResetPassword(String targetUsername) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, targetUsername);
        User user = userMapper.selectOne(wrapper);

        if (user == null) {
            throw new IllegalArgumentException("用户不存在：" + targetUsername);
        }

        user.setPassword(passwordEncoder.encode("123456"));
        userMapper.updateById(user);

        // 重置密码后强制该用户所有设备重新登录
        invalidateTokensAfterPasswordChange(targetUsername);

        // 发送密码重置通知邮件
        if (user.getEmail() != null) {
            try {
                emailService.sendHtmlMail(user.getEmail(),
                    "密码已重置 - 宠物管理系统",
                    emailService.buildPasswordResetEmail(targetUsername));
            } catch (Exception e) {
                // 邮件发送失败不影响重置流程
            }
        }
    }

    // ==================== 短信验证码相关业务 ====================

    @Override
    public void resetPasswordBySms(String phone, String smsCode, String newPassword) {
        // 1. 校验密码复杂度
        String pwdError = PasswordValidator.validate(newPassword);
        if (pwdError != null) {
            throw new IllegalArgumentException(pwdError);
        }

        // 2. 验证短信验证码
        if (!smsService.verifyCode(phone, smsCode, Scene.RESET_PASSWORD)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }

        // 3. 根据手机号查找用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, phone);
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new IllegalArgumentException("该手机号未注册");
        }

        // 4. 更新密码
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);

        // 重置密码后强制该用户所有设备重新登录
        invalidateTokensAfterPasswordChange(user.getUsername());
    }

    @Override
    public void changePhone(String username, String smsCode, String newPhone) {
        // 1. 校验新手机号格式
        if (newPhone == null || !newPhone.matches("^1[3-9]\\d{9}$")) {
            throw new IllegalArgumentException("请输入有效的手机号");
        }

        // 2. 查找当前用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        // 3. 确认用户已有绑定手机
        String oldPhone = user.getPhone();
        if (oldPhone == null || oldPhone.isEmpty()) {
            throw new IllegalArgumentException("当前未绑定手机号，请使用绑定功能");
        }

        // 4. 验证旧手机的短信验证码
        if (!smsService.verifyCode(oldPhone, smsCode, Scene.CHANGE_PHONE)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }

        // 5. 检查新手机号是否已被其他用户绑定
        LambdaQueryWrapper<User> phoneWrapper = new LambdaQueryWrapper<>();
        phoneWrapper.eq(User::getPhone, newPhone);
        if (userMapper.selectCount(phoneWrapper) > 0) {
            throw new IllegalArgumentException("该手机号已被其他账号绑定");
        }

        // 6. 更新手机号
        user.setPhone(newPhone);
        userMapper.updateById(user);
    }

    @Override
    public void bindPhone(String username, String phone, String smsCode) {
        // 1. 校验手机号格式
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new IllegalArgumentException("请输入有效的手机号");
        }

        // 2. 查找当前用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        // 3. 确认用户当前未绑定手机
        if (user.getPhone() != null && !user.getPhone().isEmpty()) {
            throw new IllegalArgumentException("已绑定手机号，请使用修改绑定功能");
        }

        // 4. 验证短信验证码
        if (!smsService.verifyCode(phone, smsCode, Scene.BIND_PHONE)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }

        // 5. 检查手机号是否已被其他用户绑定
        LambdaQueryWrapper<User> phoneWrapper = new LambdaQueryWrapper<>();
        phoneWrapper.eq(User::getPhone, phone);
        if (userMapper.selectCount(phoneWrapper) > 0) {
            throw new IllegalArgumentException("该手机号已被其他账号绑定");
        }

        // 6. 绑定手机号
        user.setPhone(phone);
        userMapper.updateById(user);
    }

    @Override
    public void verifyPhone(String username, String smsCode) {
        // 1. 查找当前用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        // 2. 确认用户已绑定手机
        String phone = user.getPhone();
        if (phone == null || phone.isEmpty()) {
            throw new IllegalArgumentException("当前未绑定手机号");
        }

        // 3. 验证短信验证码
        if (!smsService.verifyCode(phone, smsCode, Scene.VERIFY_PHONE)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }
    }

}
