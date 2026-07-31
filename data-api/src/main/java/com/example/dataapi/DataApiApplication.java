package com.example.dataapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.example.dataapi.config.InternalTokenProperties;

@SpringBootApplication
@EnableConfigurationProperties(InternalTokenProperties.class)
public class DataApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DataApiApplication.class, args);
    }
}
