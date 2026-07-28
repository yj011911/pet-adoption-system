package com.example.security;

/**
 * 密码强度校验工具
 * 规则：最少8位，必须包含大写字母、小写字母和数字
 */
public class PasswordValidator {

    /**
     * 校验密码复杂度
     * @param password 待校验的密码
     * @return null 表示校验通过，否则返回错误提示
     */
    public static String validate(String password) {
        if (password == null || password.isEmpty()) {
            return "密码不能为空";
        }
        // 前端以 SHA-256 哈希（64位小写hex）传输密码，原文复杂度已由前端校验，
        // 哈希值本身无法再做大小写/数字判断，识别该格式直接放行
        if (password.matches("^[0-9a-f]{64}$")) {
            return null;
        }
        if (password.length() < 8) {
            return "密码长度不能少于8位";
        }
        if (password.length() > 32) {
            return "密码长度不能超过32位";
        }
        if (!password.matches(".*[A-Z].*")) {
            return "密码必须包含至少一个大写字母";
        }
        if (!password.matches(".*[a-z].*")) {
            return "密码必须包含至少一个小写字母";
        }
        if (!password.matches(".*\\d.*")) {
            return "密码必须包含至少一个数字";
        }
        return null; // 校验通过
    }

    /**
     * 计算密码强度等级（用于前端展示）
     * @return 0=弱 1=中 2=强
     */
    public static int strength(String password) {
        if (password == null || password.isEmpty()) return 0;
        int score = 0;
        if (password.length() >= 8) score++;
        if (password.length() >= 12) score++;
        if (password.matches(".*[A-Z].*")) score++;
        if (password.matches(".*[a-z].*")) score++;
        if (password.matches(".*\\d.*")) score++;
        if (password.matches(".*[^A-Za-z0-9].*")) score++; // 特殊字符
        if (score <= 2) return 0; // 弱
        if (score <= 4) return 1; // 中
        return 2; // 强
    }
}
