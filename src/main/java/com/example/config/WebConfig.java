package com.example.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.example.security.JwtInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Value ( "${upload.path}" )
    private String uploadPath;

    @Override
    public void addInterceptors(InterceptorRegistry registry){
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/pets/**", "/auth/**", "/users/**", "/favorites/**", "/comments/**", "/announcements/**", "/species/**", "/posts/**", "/stats/**", "/notifications/**", "/appointments/**")
                .excludePathPatterns("/auth/login","/auth/register","/index.html","/","/announcements/published","/sms/**");    // 放行登录、注册、首页、公告列表
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry){
        registry.addResourceHandler ( "/images/**" )
                .addResourceLocations ( "file:" + uploadPath );
    }

}
