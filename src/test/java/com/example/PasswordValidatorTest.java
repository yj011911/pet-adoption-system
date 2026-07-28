package com.example;

import com.example.security.PasswordValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PasswordValidator 单元测试
 * 纯 Java 单元测试，不需要 Spring 容器
 */
@DisplayName("密码校验器测试")
class PasswordValidatorTest {

    // ==================== validate() 测试 ====================

    @Test
    @DisplayName("合法密码应返回 null（校验通过）")
    void validate_validPassword_returnsNull() {
        assertNull(PasswordValidator.validate("Abc12345"));
    }

    @Test
    @DisplayName("null 密码应返回错误提示")
    void validate_nullPassword_returnsError() {
        assertEquals("密码不能为空", PasswordValidator.validate(null));
    }

    @Test
    @DisplayName("空字符串密码应返回错误提示")
    void validate_emptyPassword_returnsError() {
        assertEquals("密码不能为空", PasswordValidator.validate(""));
    }

    @Test
    @DisplayName("少于8位的密码应返回错误提示")
    void validate_shortPassword_returnsError() {
        assertEquals("密码长度不能少于8位", PasswordValidator.validate("Ab1"));
    }

    @Test
    @DisplayName("超过32位的密码应返回错误提示")
    void validate_longPassword_returnsError() {
        String longPassword = "Aa1" + "x".repeat(30); // 33 characters
        assertEquals("密码长度不能超过32位", PasswordValidator.validate(longPassword));
    }

    @Test
    @DisplayName("前端传来的SHA-256哈希（64位小写hex）应直接通过")
    void validate_sha256Hash_passes() {
        // sha256("123456")
        String hash = "8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92";
        assertNull(PasswordValidator.validate(hash));
    }

    @Test
    @DisplayName("不含大写字母的密码应返回错误提示")
    void validate_noUppercase_returnsError() {
        assertEquals("密码必须包含至少一个大写字母",
                PasswordValidator.validate("abc12345"));
    }

    @Test
    @DisplayName("不含小写字母的密码应返回错误提示")
    void validate_noLowercase_returnsError() {
        assertEquals("密码必须包含至少一个小写字母",
                PasswordValidator.validate("ABC12345"));
    }

    @Test
    @DisplayName("不含数字的密码应返回错误提示")
    void validate_noDigit_returnsError() {
        assertEquals("密码必须包含至少一个数字",
                PasswordValidator.validate("Abcdefgh"));
    }

    @Test
    @DisplayName("含特殊字符的合法密码应校验通过")
    void validate_withSpecialChars_returnsNull() {
        assertNull(PasswordValidator.validate("Abc12345!@#"));
    }

    // ==================== strength() 测试 ====================

    @Test
    @DisplayName("弱密码：只满足最低要求")
    void strength_weakPassword_returnsZero() {
        // "ab1"：length<8=0 + lowercase=1 + digit=1 → score=2 → 弱(0)
        assertEquals(0, PasswordValidator.strength("ab1"));
    }

    @Test
    @DisplayName("空密码强度为0")
    void strength_emptyPassword_returnsZero() {
        assertEquals(0, PasswordValidator.strength(""));
    }

    @Test
    @DisplayName("null密码强度为0")
    void strength_nullPassword_returnsZero() {
        assertEquals(0, PasswordValidator.strength(null));
    }

    @Test
    @DisplayName("中等强度密码")
    void strength_mediumPassword_returnsOne() {
        // 8位 + 大写 + 小写 + 数字 = 4分 → 中等(score<=4)
        assertEquals(1, PasswordValidator.strength("Abc12345"));
    }

    @Test
    @DisplayName("强密码：满足所有条件")
    void strength_strongPassword_returnsTwo() {
        // 12位+ + 大写 + 小写 + 数字 + 特殊字符 = 6分 → 强
        assertEquals(2, PasswordValidator.strength("Abc12345!@#def"));
    }
}
