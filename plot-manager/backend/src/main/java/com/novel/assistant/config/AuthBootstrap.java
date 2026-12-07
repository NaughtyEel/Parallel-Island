package com.novel.assistant.config;

import com.novel.assistant.service.AuthService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动保证至少有一个可写账号。
 * 默认 admin / reality2026，登录后建议立刻改密码。
 */
@Component
public class AuthBootstrap implements ApplicationRunner {

    private final AuthService authService;

    public AuthBootstrap(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void run(ApplicationArguments args) {
        authService.ensureDefaultUser();
    }
}
