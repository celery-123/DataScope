package com.datascope.monitor.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        //允许的前端源
        config.setAllowedOriginPatterns(List.of(
                "http://localhost:5173",   // Vite 默认端口
                "http://localhost:5174",   // Vite 端口被占用时的备选
                "http://127.0.0.1:5173",   // 本地回环地址
                "http://localhost:*"        // 允许 localhost 任意端口（Vite动态端口时省心
        ));

        //允许的请求方式
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));

        //允许的请求头
        config.setExposedHeaders(List.of("*"));

        //允许携带凭证
        config.setAllowCredentials( true);

        //预检请求缓存时间
        config.setMaxAge(3600L);

        //允许暴露的请求头
        config.setExposedHeaders(List.of("*"));

        //应用规则到所有路径
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
