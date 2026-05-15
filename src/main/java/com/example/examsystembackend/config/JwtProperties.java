package com.example.examsystembackend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "exam.jwt")
public class JwtProperties {

    private String secret;

    private Long expireSeconds;
}
