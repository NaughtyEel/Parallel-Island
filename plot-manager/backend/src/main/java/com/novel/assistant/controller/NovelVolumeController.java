package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.NovelVolume;
import com.novel.assistant.repository.NovelVolumeRepository;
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
@RequestMapping("/api/novel/volume")
public class NovelVolumeController {

    private final NovelVolumeRepository novelVolumeRepository;
    private final WorkService workService;

    public NovelVolumeController(NovelVolumeRepository novelVolumeRepository,
                                 WorkService workService) {
        this.novelVolumeRepository = novelVolumeRepository;
        this.workService = workService;
    }

    @GetMapping
    public Result<List<NovelVolume>> list(@RequestParam Long partId) {
        return Result.ok(novelVolumeRepository.findByPartIdOrderByOrderNumAscIdAsc(partId));
    }

    @PostMapping
    public Result<NovelVolume> create(@RequestBody NovelVolume body) {
        body.setId(null);
        if (body.getOrderNum() == null) body.setOrderNum(1);
        if (body.getPartId() == null) {
            throw new IllegalArgumentException("partId is required");
        }
        NovelVolume saved = novelVolumeRepository.save(body);
        workService.touchByPart(saved.getPartId());
        return Result.ok(saved);
    }

    @PutMapping("/{id}")
    public Result<NovelVolume> update(@PathVariable Long id, @RequestBody NovelVolume body) {
        NovelVolume existing = novelVolumeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("volume not found: " + id));
        if (body.getPartId() != null) existing.setPartId(body.getPartId());
        if (body.getTitle() != null) existing.setTitle(body.getTitle());
        if (body.getOrderNum() != null) existing.setOrderNum(body.getOrderNum());
        if (body.getOpening() != null) existing.setOpening(body.getOpening());
        if (body.getEnding() != null) existing.setEnding(body.getEnding());
        NovelVolume saved = novelVolumeRepository.save(existing);
        workService.touchByPart(saved.getPartId());
        return Result.ok(saved);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!novelVolumeRepository.existsById(id)) {
            throw new NotFoundException("volume not found: " + id);
        }
        workService.touchByVolume(id);
        novelVolumeRepository.deleteById(id);
        return Result.ok(null);
    }
}
