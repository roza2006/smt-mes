package com.smtmes;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.smtmes.mapper")
public class SmtMesApplication {
    public static void main(String[] args) {
        SpringApplication.run(SmtMesApplication.class, args);
    }
}
