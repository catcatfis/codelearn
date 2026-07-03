package com.cupk.codelearn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CodeLearnApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeLearnApplication.class, args);
        System.out.println("========================================");
        System.out.println("  CodeLearn 智能编程学习平台启动成功！");
        System.out.println("  API文档: http://localhost:8080/api/doc.html");
        System.out.println("========================================");
    }
}
