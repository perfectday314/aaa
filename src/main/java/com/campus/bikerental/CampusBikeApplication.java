package com.campus.bikerental;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.campus.bike")
@EnableJpaRepositories(basePackages = "com.campus.bike.dao")
@EntityScan(basePackages = "aaa.com.campus.bike.entity")
@EnableScheduling
public class CampusBikeApplication {
    public static void main(String[] args) {
        SpringApplication.run(CampusBikeApplication.class, args);
    }
}