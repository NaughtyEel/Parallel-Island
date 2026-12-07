package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.dto.SegmentDetailDTO;
import com.novel.assistant.entity.NovelSegment;
import com.novel.assistant.entity.WorldView;
import com.novel.assistant.repository.NovelSegmentRepository;
import com.novel.assistant.repository.SegmentRelationRepository;
import com.novel.assistant.repository.WorldViewRepository;
import com.novel.assistant.service.WorkService;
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

    private final NovelSegmentRepository novelSegmentRepository;
    private final WorldViewRepository worldViewRepository;
    private final SegmentRelationRepository segmentRelationRepository;
    private final com.novel.assistant.repository.SegmentSuggestionRepository suggestionRepository;
    private final WorkService workService;

    public NovelSegmentController(NovelSegmentRepository novelSegmentRepository,
                                  WorldViewRepository worldViewRepository,
                                  SegmentRelationRepository segmentRelationRepository,
                                  com.novel.assistant.repository.SegmentSuggestionRepository suggestionRepository,
                                  WorkService workService) {
        this.novelSegmentRepository = novelSegmentRepository;
        this.worldViewRepository = worldViewRepository;
        this.segmentRelationRepository = segmentRelationRepository;
        this.suggestionRepository = suggestionRepository;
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
        NovelSegment saved = novelSegmentRepository.save(body);
        workService.touchBySection(saved.getSectionId());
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
        NovelSegment saved = novelSegmentRepository.save(existing);
        workService.touchBySection(saved.getSectionId());
        return Result.ok(saved);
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
        // Manually clean join-table orphans and segment-relation references
        segmentRelationRepository.deleteByFromSegmentIdOrToSegmentId(id, id);
        novelSegmentRepository.deleteById(id);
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
