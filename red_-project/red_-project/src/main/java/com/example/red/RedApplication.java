package com.example.red;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@ServletComponentScan
@MapperScan("com.example.red.Mapper")
@EnableAsync
public class RedApplication {
    public static void main(String[] args) {
        SpringApplication.run(RedApplication.class, args);
    }
}
