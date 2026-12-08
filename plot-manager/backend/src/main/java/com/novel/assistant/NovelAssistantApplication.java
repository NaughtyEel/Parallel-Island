package com.novel.assistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NovelAssistantApplication {
    public static void main(String[] args) {
        SpringApplication.run(NovelAssistantApplication.class, args);
    }
}
