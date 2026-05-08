package com.example.sentinel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SentinelApplication {
    public static void main(String[] args) {
        SpringApplication.run(SentinelApplication.class, args);
        System.out.println("====================================");
        System.out.println("  Sentinel Demo 启动成功！");
        System.out.println("  请访问: http://localhost:8080");
        System.out.println("  控制台: http://localhost:8080/sentinel-demo/hello");
        System.out.println("====================================");
    }
}
