package com.xinchuang;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 信创改造分析平台主应用
 * 
 * @author Sisyphus
 * @since 2026-03-14
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableAsync
@EnableScheduling
@EnableConfigurationProperties
public class AnalysisPlatformApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(AnalysisPlatformApplication.class, args);
        System.out.println("""
            
            ╔═══════════════════════════════════════════════════════════╗
            ║                                                           ║
            ║        信创改造分析平台 - Xinchuang Analysis Platform       ║
            ║                                                           ║
            ║        Version: 0.1.0-SNAPSHOT                            ║
            ║        Java: 21                                           ║
            ║        Spring Boot: 3.2.0                                 ║
            ║                                                           ║
            ╚═══════════════════════════════════════════════════════════╝
            
            """);
    }
}
