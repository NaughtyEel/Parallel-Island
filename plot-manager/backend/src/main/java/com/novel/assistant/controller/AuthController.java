package com.novel.assistant.controller;

import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.AppUser;
import com.novel.assistant.repository.AppUserRepository;
import com.novel.assistant.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AppUserRepository userRepository;

    public AuthController(AuthService authService, AppUserRepository userRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
    }

    /** 登录：成功返回令牌，可多设备同时登录（各自持有一个令牌）。 */
    @PostMapping("/login")
    public ResponseEntity<Result<Map<String, Object>>> login(@RequestBody Map<String, String> body) {
        Optional<Map<String, Object>> result =
                authService.login(body.get("username"), body.get("password"));
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Result.error(401, "用户名或密码错误"));
        }
        return ResponseEntity.ok(Result.ok(result.get()));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authService.logout(token);
        return Result.ok(null);
    }

    /** 当前身份；没带令牌返回游客。 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(
            @RequestHeader(value = "X-Auth-Token", required = false) String token) {
        return Result.ok(authService.userOf(token)
                .<Map<String, Object>>map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("username", u.getUsername());
                    m.put("guest", false);
                    return m;
                })
                .orElseGet(() -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("guest", true);
                    return m;
                }));
    }

    /** 修改密码：旧密码校验通过后，除当前设备外的令牌全部失效。 */
    @PutMapping("/password")
    public ResponseEntity<Result<Void>> changePassword(
            @RequestHeader(value = "X-Auth-Token", required = false) String token,
            @RequestBody Map<String, String> body) {
        Optional<AppUser> user = authService.userOf(token);
        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Result.error(401, "需要登录"));
        }
        String oldPwd = body.get("oldPassword");
        String newPwd = body.get("newPassword");
        if (newPwd == null || newPwd.length() < 6) {
            return ResponseEntity.badRequest().body(Result.error(400, "新密码至少 6 位"));
        }
        if (!authService.changePassword(user.get(), oldPwd, newPwd)) {
            return ResponseEntity.badRequest().body(Result.error(400, "原密码不正确"));
        }
        authService.logout(token);
        return ResponseEntity.ok(Result.ok(null));
    }
}
