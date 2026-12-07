package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.NovelPart;
import com.novel.assistant.entity.NovelSection;
import com.novel.assistant.entity.NovelSegment;
import com.novel.assistant.entity.NovelVolume;
import com.novel.assistant.entity.SegmentSuggestion;
import com.novel.assistant.repository.NovelPartRepository;
import com.novel.assistant.repository.NovelSectionRepository;
import com.novel.assistant.repository.NovelSegmentRepository;
import com.novel.assistant.repository.NovelVolumeRepository;
import com.novel.assistant.repository.SegmentSuggestionRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 片段建议（投稿）：游客可提交，开发者登录后审核（采纳/驳回）。
 * 状态：0 = 待看，1 = 采纳，2 = 驳回。
 */
@RestController
public class SegmentSuggestionController {

    private static final int MAX_LENGTH = 2000;

    private final SegmentSuggestionRepository suggestionRepository;
    private final NovelSegmentRepository segmentRepository;
    private final NovelSectionRepository sectionRepository;
    private final NovelVolumeRepository volumeRepository;
    private final NovelPartRepository partRepository;

    public SegmentSuggestionController(SegmentSuggestionRepository suggestionRepository,
                                       NovelSegmentRepository segmentRepository,
                                       NovelSectionRepository sectionRepository,
                                       NovelVolumeRepository volumeRepository,
                                       NovelPartRepository partRepository) {
        this.suggestionRepository = suggestionRepository;
        this.segmentRepository = segmentRepository;
        this.sectionRepository = sectionRepository;
        this.volumeRepository = volumeRepository;
        this.partRepository = partRepository;
    }

    @GetMapping("/api/segment/{id}/suggestions")
    public Result<List<SegmentSuggestion>> list(@PathVariable Long id) {
        return Result.ok(suggestionRepository.findBySegmentIdOrderByIdDesc(id));
    }

    /** 提交建议：游客唯一被允许的写操作。 */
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
        s.setStatus(0);
        return Result.ok(suggestionRepository.save(s));
    }

    /** 审核：status 0/1/2（也可以传 resolved 兼容旧调用）。 */
    @PutMapping("/api/suggestion/{id}")
    public Result<SegmentSuggestion> update(@PathVariable Long id,
                                            @RequestBody Map<String, Object> body) {
        SegmentSuggestion s = suggestionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("suggestion not found: " + id));
        Integer status = null;
        Object rawStatus = body == null ? null : body.get("status");
        Object legacy = body == null ? null : body.get("resolved");
        if (rawStatus instanceof Number) {
            status = ((Number) rawStatus).intValue();
        } else if (legacy instanceof Number) {
            status = ((Number) legacy).intValue() == 0 ? 0 : 1;
        }
        if (status != null) {
            if (status < 0 || status > 2) status = 0;
            s.setStatus(status);
            s.setResolved(status == 1 ? 1 : 0);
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

    /**
     * 扁平的建议列表：某个部下所有建议逐条返回，供游客浏览（游客默认只看得到这个）。
     */
    @GetMapping("/api/suggestion/list")
    public Result<List<Map<String, Object>>> listByPart(@RequestParam Long partId) {
        NovelPart part = partRepository.findById(partId)
                .orElseThrow(() -> new NotFoundException("part not found: " + partId));

        Map<Long, NovelSegment> segMap = new java.util.LinkedHashMap<>();
        Map<Long, String> segmentSection = new HashMap<>();
        for (NovelVolume v : volumeRepository.findByPartIdOrderByOrderNumAscIdAsc(partId)) {
            for (NovelSection sec : sectionRepository.findByVolumeIdOrderByOrderNumAsc(v.getId())) {
                for (NovelSegment seg : segmentRepository.findBySectionIdOrderByOrderNumAscIdAsc(sec.getId())) {
                    segMap.put(seg.getId(), seg);
                    segmentSection.put(seg.getId(), sec.getTitle());
                }
            }
        }
        if (segMap.isEmpty()) return Result.ok(new ArrayList<>());

        List<Map<String, Object>> rows = new ArrayList<>();
        for (SegmentSuggestion s : suggestionRepository.findBySegmentIdInOrderByIdDesc(segMap.keySet())) {
            NovelSegment seg = segMap.get(s.getSegmentId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("segmentId", s.getSegmentId());
            m.put("segmentTitle", seg == null ? "" : seg.getTitle());
            m.put("sectionTitle", segmentSection.getOrDefault(s.getSegmentId(), ""));
            m.put("partTitle", part.getTitle());
            m.put("author", s.getAuthor());
            m.put("content", s.getContent());
            m.put("status", s.getStatus() == null ? 0 : s.getStatus());
            m.put("createdAt", s.getCreatedAt());
            rows.add(m);
        }
        return Result.ok(rows);
    }

    /**
     * 按片段汇总的待办列表：某个部下每个有投稿的片段一行，带三种状态计数。
     * 排序：待看多的在前，其次看最近投稿时间。
     */
    @GetMapping("/api/suggestion/summary")
    public Result<List<Map<String, Object>>> summary(@RequestParam Long partId) {
        NovelPart part = partRepository.findById(partId)
                .orElseThrow(() -> new NotFoundException("part not found: " + partId));

        // 收集该部下所有片段，并记住它们的层级标题
        Map<Long, NovelSegment> segMap = new LinkedHashMap<>();
        Map<Long, String> sectionTitles = new HashMap<>();
        Map<Long, String> segmentSection = new HashMap<>();
        for (NovelVolume v : volumeRepository.findByPartIdOrderByOrderNumAscIdAsc(partId)) {
            for (NovelSection sec : sectionRepository.findByVolumeIdOrderByOrderNumAsc(v.getId())) {
                sectionTitles.put(sec.getId(), sec.getTitle());
                for (NovelSegment seg : segmentRepository.findBySectionIdOrderByOrderNumAscIdAsc(sec.getId())) {
                    segMap.put(seg.getId(), seg);
                    segmentSection.put(seg.getId(), sec.getTitle());
                }
            }
        }
        if (segMap.isEmpty()) return Result.ok(new ArrayList<>());

        List<SegmentSuggestion> all =
                suggestionRepository.findBySegmentIdInOrderByIdDesc(segMap.keySet());

        Map<Long, Map<String, Object>> agg = new LinkedHashMap<>();
        for (SegmentSuggestion s : all) {
            Map<String, Object> row = agg.computeIfAbsent(s.getSegmentId(), k -> {
                NovelSegment seg = segMap.get(k);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("segmentId", k);
                m.put("segmentTitle", seg == null ? "" : seg.getTitle());
                m.put("sectionTitle", segmentSection.getOrDefault(k, ""));
                m.put("partTitle", part.getTitle());
                m.put("pending", 0);
                m.put("accepted", 0);
                m.put("rejected", 0);
                m.put("total", 0);
                m.put("latestAt", 0L);
                m.put("latestContent", "");
                m.put("latestAuthor", "");
                return m;
            });
            int status = s.getStatus() == null ? 0 : s.getStatus();
            row.put("total", (Integer) row.get("total") + 1);
            if (status == 1) row.put("accepted", (Integer) row.get("accepted") + 1);
            else if (status == 2) row.put("rejected", (Integer) row.get("rejected") + 1);
            else row.put("pending", (Integer) row.get("pending") + 1);

            long at = s.getCreatedAt() == null ? 0L : s.getCreatedAt();
            if (at > (Long) row.get("latestAt")) {
                row.put("latestAt", at);
                row.put("latestContent", s.getContent());
                row.put("latestAuthor", s.getAuthor());
            }
        }

        List<Map<String, Object>> rows = new ArrayList<>(agg.values());
        rows.sort(Comparator
                .comparing((Map<String, Object> m) -> -((Integer) m.get("pending")))
                .thenComparing(m -> -((Long) m.get("latestAt"))));
        return Result.ok(rows);
    }
}
