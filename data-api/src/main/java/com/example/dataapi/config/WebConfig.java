package com.example.dataapi.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.example.dataapi.web.InternalTokenFilter;

@Configuration
public class WebConfig {

    @Bean
    public FilterRegistrationBean<InternalTokenFilter> internalTokenFilter(
            InternalTokenProperties properties, ObjectMapper objectMapper) {
        var registration = new FilterRegistrationBean<>(new InternalTokenFilter(properties.token(), objectMapper));
        registration.addUrlPatterns("/api/*");
        return registration;
    }
}
