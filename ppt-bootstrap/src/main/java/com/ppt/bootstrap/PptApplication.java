package com.ppt.bootstrap;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(scanBasePackages = "com.ppt")
@MapperScan("com.ppt.infrastructure.persistence.mapper")
@EnableAsync
public class PptApplication {
    public static void main(String[] args) {
        SpringApplication.run(PptApplication.class, args);
    }
}
