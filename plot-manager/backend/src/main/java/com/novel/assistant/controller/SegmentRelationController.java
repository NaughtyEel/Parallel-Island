package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.SegmentRelation;
import com.novel.assistant.repository.SegmentRelationRepository;
import com.novel.assistant.service.WorkService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/segment/relation")
public class SegmentRelationController {

    private final SegmentRelationRepository segmentRelationRepository;
    private final WorkService workService;

    public SegmentRelationController(SegmentRelationRepository segmentRelationRepository,
                                     WorkService workService) {
        this.segmentRelationRepository = segmentRelationRepository;
        this.workService = workService;
    }

    @GetMapping
    public Result<List<SegmentRelation>> listByPart(@RequestParam Long partId) {
        return Result.ok(segmentRelationRepository.findByPartId(partId));
    }

    @PostMapping
    public Result<SegmentRelation> create(@RequestBody SegmentRelation body) {
        body.setId(null);
        if (body.getFromSegmentId() == null || body.getToSegmentId() == null) {
            throw new IllegalArgumentException("fromSegmentId and toSegmentId are required");
        }
        if (body.getDescription() == null) body.setDescription("");
        if (body.getArrow() == null) body.setArrow(1);
        SegmentRelation saved = segmentRelationRepository.save(body);
        workService.touchBySegment(saved.getFromSegmentId());
        return Result.ok(saved);
    }

    @PutMapping("/{id}")
    public Result<SegmentRelation> update(@PathVariable Long id, @RequestBody SegmentRelation body) {
        SegmentRelation existing = segmentRelationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment relation not found: " + id));
        if (body.getFromSegmentId() != null) existing.setFromSegmentId(body.getFromSegmentId());
        if (body.getToSegmentId() != null) existing.setToSegmentId(body.getToSegmentId());
        if (body.getDescription() != null) existing.setDescription(body.getDescription());
        if (body.getArrow() != null) existing.setArrow(body.getArrow());
        SegmentRelation saved = segmentRelationRepository.save(existing);
        workService.touchBySegment(saved.getFromSegmentId());
        return Result.ok(saved);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!segmentRelationRepository.existsById(id)) {
            throw new NotFoundException("segment relation not found: " + id);
        }
        workService.touchBySegment(segmentRelationRepository.findById(id)
                .map(SegmentRelation::getFromSegmentId).orElse(null));
        segmentRelationRepository.deleteById(id);
        return Result.ok(null);
    }
}
