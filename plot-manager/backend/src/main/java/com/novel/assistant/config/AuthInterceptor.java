package com.novel.assistant.config;

import com.novel.assistant.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 写操作鉴权：GET 放行（游客可看），其余方法必须带有效令牌。
 * {@code /api/auth/**} 本身放行，否则没法登录。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 游客（未登录）可以读的范围：只有剧情结构本身。
     * 世界观、人物、素材等模块需要登录后再看。
     */
    /** POST /api/segment/{数字}/suggestion */
    private static final java.util.regex.Pattern SUGGESTION_POST =
            java.util.regex.Pattern.compile("^/api/segment/\\d+/suggestion$");

    private static final class SuggestionPath {
        static boolean matches(String path, String method) {
            return HttpMethod.POST.matches(method) && SUGGESTION_POST.matcher(path).matches();
        }
    }

    private boolean guestReadable(String path) {
        return path.startsWith("/api/auth/")
                || path.startsWith("/api/work")
                || path.startsWith("/api/novel/")
                || path.startsWith("/api/segment/")
                || path.equals("/api/suggestion/list")
                // 人设：人物、人物素材、世界观——游客可看，写入仍需登录
                || path.startsWith("/api/character")
                || path.startsWith("/api/world-view")
                || path.startsWith("/api/files/");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String path = request.getRequestURI();
        boolean safe = HttpMethod.GET.matches(request.getMethod())
                || HttpMethod.HEAD.matches(request.getMethod())
                || HttpMethod.OPTIONS.matches(request.getMethod());

        // 登录相关接口永远放行，否则没法登录
        if (path.startsWith("/api/auth/")) {
            return true;
        }

        // 读请求：游客只放行剧情结构相关接口
        if (safe && guestReadable(path)) {
            return true;
        }

        // 唯一的写例外：游客提交片段建议
        if (SuggestionPath.matches(path, request.getMethod())) {
            return true;
        }

        String token = request.getHeader("X-Auth-Token");
        if (authService.userOf(token).isPresent()) {
            return true;
        }

        // 读请求被挡 => 该模块需要登录；写请求被挡 => 游客只读
        if (safe) {
            write(response, 403, "该模块需要登录后查看");
            return false;
        }

        write(response, 401, "游客只能查看，请先登录后再修改");
        return false;
    }

    private void write(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"code\":" + status + ",\"message\":\"" + message + "\",\"data\":null}");
    }
}
