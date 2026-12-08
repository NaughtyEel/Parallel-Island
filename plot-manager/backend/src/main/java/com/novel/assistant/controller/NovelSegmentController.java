package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.dto.SegmentDetailDTO;
import com.novel.assistant.entity.NovelSegment;
import com.novel.assistant.entity.WorldView;
import com.novel.assistant.repository.NovelSegmentRepository;
import com.novel.assistant.repository.SegmentImageRepository;
import com.novel.assistant.repository.SegmentRelationRepository;
import com.novel.assistant.repository.WorldViewRepository;
import com.novel.assistant.service.WorkService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/novel/segment")
public class NovelSegmentController {

    private static final Logger log = LoggerFactory.getLogger(NovelSegmentController.class);

    private final NovelSegmentRepository novelSegmentRepository;
    private final WorldViewRepository worldViewRepository;
    private final SegmentRelationRepository segmentRelationRepository;
    private final com.novel.assistant.repository.SegmentSuggestionRepository suggestionRepository;
    private final SegmentImageRepository segmentImageRepository;
    private final WorkService workService;

    public NovelSegmentController(NovelSegmentRepository novelSegmentRepository,
                                  WorldViewRepository worldViewRepository,
                                  SegmentRelationRepository segmentRelationRepository,
                                  com.novel.assistant.repository.SegmentSuggestionRepository suggestionRepository,
                                  SegmentImageRepository segmentImageRepository,
                                  WorkService workService) {
        this.novelSegmentRepository = novelSegmentRepository;
        this.worldViewRepository = worldViewRepository;
        this.segmentRelationRepository = segmentRelationRepository;
        this.suggestionRepository = suggestionRepository;
        this.segmentImageRepository = segmentImageRepository;
        this.workService = workService;
    }

    @GetMapping
    public Result<List<NovelSegment>> list(@RequestParam Long sectionId) {
        return Result.ok(novelSegmentRepository.findBySectionIdOrderByOrderNumAscIdAsc(sectionId));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Result<SegmentDetailDTO> get(@PathVariable Long id) {
        NovelSegment s = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        return Result.ok(toDetail(s));
    }

    @PostMapping
    public Result<NovelSegment> create(@RequestBody NovelSegment body) {
        body.setId(null);
        // Do not carry associations from the create payload; start with empty sets.
        body.setWorldViews(new java.util.HashSet<>());
        body.setCharacters(new java.util.HashSet<>());
        if (body.getOrderNum() == null) body.setOrderNum(1);
        if (body.getDescription() == null) body.setDescription("");
        if (body.getBackgroundStory() == null) body.setBackgroundStory("");
        if (body.getSectionId() == null) {
            throw new IllegalArgumentException("sectionId is required");
        }
        body.setUpdatedAt(System.currentTimeMillis());
        NovelSegment saved = novelSegmentRepository.save(body);
        workService.touchBySection(saved.getSectionId());
        log.info("[segment] 新建 id={} section={} title={}", saved.getId(), saved.getSectionId(), saved.getTitle());
        return Result.ok(saved);
    }

    @PutMapping("/{id}")
    public Result<NovelSegment> update(@PathVariable Long id, @RequestBody NovelSegment body) {
        NovelSegment existing = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        if (body.getSectionId() != null) existing.setSectionId(body.getSectionId());
        if (body.getTitle() != null) existing.setTitle(body.getTitle());
        if (body.getDescription() != null) existing.setDescription(body.getDescription());
        if (body.getBackgroundStory() != null) existing.setBackgroundStory(body.getBackgroundStory());
        // Always update locationId (null means clear — frontend always sends this field)
        existing.setLocationId(body.getLocationId());
        if (body.getOrderNum() != null) existing.setOrderNum(body.getOrderNum());
        existing.setUpdatedAt(System.currentTimeMillis());
        NovelSegment saved = novelSegmentRepository.save(existing);
        workService.touchBySection(saved.getSectionId());
        log.info("[segment] 保存 id={} title={} 正文{}字 背景{}字 地点={}",
                saved.getId(), saved.getTitle(),
                saved.getDescription() == null ? 0 : saved.getDescription().length(),
                saved.getBackgroundStory() == null ? 0 : saved.getBackgroundStory().length(),
                saved.getLocationId());
        return Result.ok(saved);
    }

    /**
     * 专门用于上移/下移：只改 order_num，绝不碰正文、地点等字段。
     * 之前的做法是由前端把整条片段 PUT 回来，而时间线数据里没有 description，
     * 一旦字段缺省就会把内容/地点清空——这条接口就是为了根治它。
     */
    @PostMapping("/{id}/move")
    @Transactional
    public Result<Void> move(@PathVariable Long id, @RequestBody java.util.Map<String, Object> body) {
        NovelSegment seg = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        int direction = 0;
        Object d = body == null ? null : body.get("direction");
        if (d instanceof Number) direction = ((Number) d).intValue();
        if (direction != -1 && direction != 1) {
            throw new IllegalArgumentException("direction must be 1 or -1");
        }

        java.util.List<NovelSegment> siblings =
                novelSegmentRepository.findBySectionIdOrderByOrderNumAscIdAsc(seg.getSectionId());
        int idx = -1;
        for (int i = 0; i < siblings.size(); i++) {
            if (siblings.get(i).getId().equals(seg.getId())) { idx = i; break; }
        }
        if (idx < 0) return Result.ok(null);
        int target = idx + direction;
        if (target < 0 || target >= siblings.size()) return Result.ok(null);

        // 交换相邻两条的 order_num，并把整段重新编号成 1..n，避免出现重复序号
        NovelSegment other = siblings.get(target);
        siblings.set(idx, other);
        siblings.set(target, seg);
        for (int i = 0; i < siblings.size(); i++) {
            NovelSegment item = siblings.get(i);
            if (!java.util.Objects.equals(item.getOrderNum(), i + 1)) {
                item.setOrderNum(i + 1);
                novelSegmentRepository.save(item);
            }
        }
        workService.touchBySection(seg.getSectionId());
        log.info("[segment] 移动 id={} title={} direction={} 新序号={}",
                seg.getId(), seg.getTitle(), direction, seg.getOrderNum());
        return Result.ok(null);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public Result<Void> delete(@PathVariable Long id) {
        if (!novelSegmentRepository.existsById(id)) {
            throw new NotFoundException("segment not found: " + id);
        }
        // 先刷新作品更新时间，再删（删完就查不到所属作品了）
        workService.touchBySegment(id);
        suggestionRepository.deleteBySegmentId(id);
        segmentImageRepository.deleteBySegmentId(id);
        // Manually clean join-table orphans and segment-relation references
        segmentRelationRepository.deleteByFromSegmentIdOrToSegmentId(id, id);
        novelSegmentRepository.deleteById(id);
        log.info("[segment] 删除 id={}", id);
        return Result.ok(null);
    }

    private SegmentDetailDTO toDetail(NovelSegment s) {
        SegmentDetailDTO dto = new SegmentDetailDTO();
        dto.setId(s.getId());
        dto.setSectionId(s.getSectionId());
        dto.setTitle(s.getTitle());
        dto.setDescription(s.getDescription());
        dto.setBackgroundStory(s.getBackgroundStory());
        dto.setLocationId(s.getLocationId());
        dto.setOrderNum(s.getOrderNum());
        if (s.getLocationId() != null) {
            WorldView loc = worldViewRepository.findById(s.getLocationId()).orElse(null);
            if (loc != null) {
                dto.setLocationName(loc.getName());
                dto.setLocationColor(loc.getColor());
            }
        }
        dto.setWorldViews(new ArrayList<>(s.getWorldViews()));
        dto.setCharacters(new ArrayList<>(s.getCharacters()));
        return dto;
    }
}
