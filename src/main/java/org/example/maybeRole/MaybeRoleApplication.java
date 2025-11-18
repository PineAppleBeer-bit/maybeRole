package org.example.maybeRole;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 主应用启动类
 * 
 * 该类是整个MaybeRole服务的入口点，负责启动Spring Boot应用
 * MaybeRole是一个微服务API元数据管理服务，提供服务发现、API元数据获取、缓存管理等功能
 * 
 * @EnableScheduling 启用Spring的定时任务功能
 * 用于支持@Scheduled注解的定时任务执行，如定时清理缓存等
 * 
 * @author maybe-role
 */
@SpringBootApplication
@EnableScheduling
public class MaybeRoleApplication {

    /**
     * 应用程序入口点
     * 
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(MaybeRoleApplication.class, args);
    }

}
