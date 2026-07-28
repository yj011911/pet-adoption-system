package com.example.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 3 全局配置
 * <p>
 * 配置内容包括：
 * <ul>
 *   <li>API 文档基本信息（标题、版本、描述、联系方式）</li>
 *   <li>JWT Bearer 认证方案（让 Knife4j 文档页面显示"Authorize"按钮）</li>
 *   <li>接口分组（公共接口 / 管理接口）</li>
 * </ul>
 * <p>
 * 启动后访问 <a href="http://localhost:8080/doc.html">http://localhost:8080/doc.html</a> 查看接口文档
 */
@Configuration
public class OpenApiConfig {

    /**
     * API 文档基本信息 + JWT 安全方案
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("宠物管理系统 API")
                        .version("1.0.0")
                        .description("基于 Spring Boot 3 + MyBatis-Plus 的宠物领养管理系统，"
                                + "包含用户认证、宠物管理、领养审核、收藏评论、系统公告等完整功能。"
                                + "\n\n### 使用说明\n"
                                + "1. 点击右上角 **Authorize** 按钮\n"
                                + "2. 在 `Authorization` 栏输入 JWT Token（格式：`Bearer xxx`，或直接粘贴 Token）\n"
                                + "3. 点击确定后即可在线调试所有需要认证的接口")
                        .contact(new Contact()
                                .name("Study Project")
                                .url("https://github.com"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")))
                // 全局安全要求：让所有接口都显示 🔒 标记
                .addSecurityItem(new SecurityRequirement().addList("Bearer Token"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Token",
                                new SecurityScheme()
                                        .name("Authorization")
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("请输入登录接口返回的 JWT Token")));
    }

    /**
     * 分组一：公共接口（普通用户 + 公开接口）
     */
    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("1-公共接口")
                .pathsToMatch("/auth/**", "/pets/list", "/pets/page", "/pets/search/**",
                        "/pets/species", "/pets/{id}", "/pets/{id}/images",
                        "/pets/{id}/apply", "/pets/my-adoptions/**", "/pets/adoption-statuses",
                        "/favorites/**", "/comments/pet/**", "/comments/{id}",
                        "/users/profile", "/users/avatar",
                        "/announcements/published")
                .build();
    }

    /**
     * 分组二：管理员接口
     */
    @Bean
    public GroupedOpenApi adminApi() {
        return GroupedOpenApi.builder()
                .group("2-管理员接口")
                .pathsToMatch("/pets/admin/**", "/pets", "/pets/{id}",
                        "/pets/upload", "/pets/{id}/images", "/pets/images/{imageId}",
                        "/auth/admin/**",
                        "/users/admin/**",
                        "/announcements/**",
                        "/comments/admin/**")
                .build();
    }
}
