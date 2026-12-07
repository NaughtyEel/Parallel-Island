package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.SegmentSuggestion;
import com.novel.assistant.repository.NovelSegmentRepository;
import com.novel.assistant.repository.SegmentSuggestionRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 片段建议：游客可提交，开发者登录后查看/处理。
 */
@RestController
public class SegmentSuggestionController {

    private static final int MAX_LENGTH = 2000;

    private final SegmentSuggestionRepository suggestionRepository;
    private final NovelSegmentRepository segmentRepository;

    public SegmentSuggestionController(SegmentSuggestionRepository suggestionRepository,
                                       NovelSegmentRepository segmentRepository) {
        this.suggestionRepository = suggestionRepository;
        this.segmentRepository = segmentRepository;
    }

    @GetMapping("/api/segment/{id}/suggestions")
    public Result<List<SegmentSuggestion>> list(@PathVariable Long id) {
        return Result.ok(suggestionRepository.findBySegmentIdOrderByIdDesc(id));
    }

    /** 提交建议：这是游客唯一被允许的写操作，在拦截器里单独放行。 */
    @PostMapping("/api/segment/{id}/suggestion")
    public Result<SegmentSuggestion> create(@PathVariable Long id,
                                            @RequestBody Map<String, String> body) {
        if (!segmentRepository.existsById(id)) {
            throw new NotFoundException("segment not found: " + id);
        }
        String content = body == null ? null : body.get("content");
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("建议内容不能为空");
        }
        content = content.trim();
        if (content.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("建议内容不能超过 " + MAX_LENGTH + " 字");
        }
        String author = body.get("author");
        if (author == null || author.trim().isEmpty()) {
            author = "游客";
        } else {
            author = author.trim();
            if (author.length() > 40) author = author.substring(0, 40);
        }

        SegmentSuggestion s = new SegmentSuggestion();
        s.setSegmentId(id);
        s.setContent(content);
        s.setAuthor(author);
        s.setCreatedAt(System.currentTimeMillis());
        s.setResolved(0);
        return Result.ok(suggestionRepository.save(s));
    }

    /** 标记已处理 / 撤销（需要登录） */
    @PutMapping("/api/suggestion/{id}")
    public Result<SegmentSuggestion> update(@PathVariable Long id,
                                            @RequestBody Map<String, Object> body) {
        SegmentSuggestion s = suggestionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("suggestion not found: " + id));
        Object resolved = body == null ? null : body.get("resolved");
        if (resolved instanceof Number) {
            s.setResolved(((Number) resolved).intValue() == 0 ? 0 : 1);
        }
        return Result.ok(suggestionRepository.save(s));
    }

    @DeleteMapping("/api/suggestion/{id}")
    @Transactional
    public Result<Void> delete(@PathVariable Long id) {
        if (!suggestionRepository.existsById(id)) {
            throw new NotFoundException("suggestion not found: " + id);
        }
        suggestionRepository.deleteById(id);
        return Result.ok(null);
    }
}
