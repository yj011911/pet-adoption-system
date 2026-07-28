package com.example;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.example.mapper")
@EnableCaching
@EnableAsync
@EnableScheduling
public class Application {
    public static void main(String[] args) {
        // 这行代码会启动内置的 Tomcat 服务器
        SpringApplication.run(Application.class, args);
        System.out.println("✅ Spring Boot 项目启动成功！访问 http://localhost:8080");
    }
}
