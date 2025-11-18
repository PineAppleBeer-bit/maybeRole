package org.example.maybeRole;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 主应用启动类
 * 
 * @EnableScheduling 启用Spring的定时任务功能
 * 用于支持@Scheduled注解的定时任务执行
 * 
 * @author maybe-role
 */
@SpringBootApplication
@EnableScheduling
public class MaybeRoleApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaybeRoleApplication.class, args);
    }

}
