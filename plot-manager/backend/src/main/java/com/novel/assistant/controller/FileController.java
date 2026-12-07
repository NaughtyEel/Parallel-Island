package com.novel.assistant.controller;

import com.novel.assistant.dto.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 图片文件存储。
 *
 * 数据库里只保存 /api/files/xxx.webp 这样的地址，真实文件放在 uploads/ 目录，
 * 避免把几百 KB 的 base64 写进 character_art 表拖慢查询。
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final Path uploadDir;

    public FileController(@Value("${app.upload-dir:uploads}") String dir) throws IOException {
        this.uploadDir = Paths.get(dir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    @PostMapping
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("file is required");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType();
        String rawExt = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String extLower = rawExt == null ? "" : rawExt.toLowerCase();
        boolean imageExt = extLower.matches("png|jpg|jpeg|webp|gif|bmp");
        if (!contentType.startsWith("image/") && !imageExt) {
            throw new IllegalArgumentException("only image uploads are allowed");
        }

        String ext = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (ext == null || ext.isBlank()) {
            ext = contentType.equals("image/png") ? "png"
                    : contentType.equals("image/webp") ? "webp"
                    : contentType.equals("image/gif") ? "gif" : "jpg";
        }
        ext = ext.toLowerCase().replaceAll("[^a-z0-9]", "");
        String name = UUID.randomUUID().toString().replace("-", "").substring(0, 20) + "." + ext;

        Path target = uploadDir.resolve(name).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new IllegalArgumentException("invalid file name");
        }
        file.transferTo(target.toFile());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", "/api/files/" + name);
        body.put("name", name);
        body.put("size", Files.size(target));
        return Result.ok(body);
    }

    @GetMapping("/{name}")
    public ResponseEntity<Resource> get(@PathVariable String name) throws IOException {
        // 只允许单层文件名，杜绝 ../ 之类的穿越
        if (name.contains("..") || name.contains("/") || name.contains("\\")) {
            return ResponseEntity.badRequest().build();
        }
        Path file = uploadDir.resolve(name).normalize();
        if (!file.startsWith(uploadDir) || !Files.exists(file)) {
            return ResponseEntity.notFound().build();
        }
        String ct = Files.probeContentType(file);
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (ct != null) {
            try {
                mediaType = MediaType.parseMediaType(ct);
            } catch (Exception ignored) {
                // 保留默认类型
            }
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header("Cache-Control", "public, max-age=86400")
                .body(new FileSystemResource(file));
    }
}
