package com.example.service;

public interface AuthService {
    /**
     * 用户登录并返回 Token
     * @param username 用户名
     * @param password 明文密码
     * @return JWT  Token
     */
    String login(String username, String password);

    /**
     * 用户注册
     * @param username 用户名
     * @param password 明文密码
     * @param email 邮箱（必填）
     * @param phone 手机号（可选）
     */
    void register(String username, String password, String email, String phone);

    /**
     * 用户修改密码（需验证旧密码）
     * @param username 当前用户名
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     */
    void changePassword(String username, String oldPassword, String newPassword);

    /**
     * 管理员重置用户密码（重置为默认密码 123456）
     * @param targetUsername 目标用户名
     */
    void adminResetPassword(String targetUsername);

    /**
     * 通过短信验证码重置密码（无需登录）
     * @param phone     注册手机号
     * @param smsCode   短信验证码
     * @param newPassword 新密码
     */
    void resetPasswordBySms(String phone, String smsCode, String newPassword);

    /**
     * 修改绑定手机号（需登录 + 验证旧手机）
     * @param username  当前用户名
     * @param smsCode   旧手机收到的验证码
     * @param newPhone  新手机号
     */
    void changePhone(String username, String smsCode, String newPhone);

    /**
     * 绑定新手机号（需登录，用户当前无手机号）
     * @param username 当前用户名
     * @param phone    要绑定的手机号
     * @param smsCode  该手机号收到的验证码
     */
    void bindPhone(String username, String phone, String smsCode);

    /**
     * 验证当前绑定的手机号（用于敏感操作前的二次验证）
     * @param username 当前用户名
     * @param smsCode  当前手机收到的验证码
     */
    void verifyPhone(String username, String smsCode);
}
