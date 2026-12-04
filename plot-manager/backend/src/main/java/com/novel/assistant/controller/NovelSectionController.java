package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.NovelSection;
import com.novel.assistant.repository.NovelSectionRepository;
import com.novel.assistant.service.WorkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/novel/section")
public class NovelSectionController {

    @Autowired
    private NovelSectionRepository sectionRepository;

    @Autowired
    private WorkService workService;

    @GetMapping
    public Result<List<NovelSection>> list(@RequestParam Long volumeId) {
        return Result.ok(sectionRepository.findByVolumeIdOrderByOrderNumAsc(volumeId));
    }

    @PostMapping
    public Result<NovelSection> create(@RequestBody NovelSection section) {
        if (section.getOrderNum() == null) {
            long count = sectionRepository.findByVolumeIdOrderByOrderNumAsc(section.getVolumeId()).size();
            section.setOrderNum((int) count + 1);
        }
        NovelSection saved = sectionRepository.save(section);
        workService.touchByVolume(saved.getVolumeId());
        return Result.ok(saved);
    }

    @PutMapping("/{id}")
    public Result<NovelSection> update(@PathVariable Long id, @RequestBody NovelSection req) {
        NovelSection section = sectionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("大段落不存在"));
        if (req.getTitle() != null) section.setTitle(req.getTitle());
        if (req.getEnding() != null) section.setEnding(req.getEnding());
        if (req.getOrderNum() != null) section.setOrderNum(req.getOrderNum());
        NovelSection saved = sectionRepository.save(section);
        workService.touchByVolume(saved.getVolumeId());
        return Result.ok(saved);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workService.touchBySection(id);
        sectionRepository.deleteById(id);
        return Result.ok(null);
    }
}
