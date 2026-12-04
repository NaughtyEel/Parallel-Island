package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.NovelPart;
import com.novel.assistant.repository.NovelPartRepository;
import com.novel.assistant.repository.WorkRepository;
import com.novel.assistant.service.PartService;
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
@RequestMapping("/api/novel/part")
public class NovelPartController {

    private final NovelPartRepository novelPartRepository;
    private final WorkRepository workRepository;
    private final WorkService workService;
    private final PartService partService;

    public NovelPartController(NovelPartRepository novelPartRepository,
                               WorkRepository workRepository,
                               WorkService workService,
                               PartService partService) {
        this.novelPartRepository = novelPartRepository;
        this.workRepository = workRepository;
        this.workService = workService;
        this.partService = partService;
    }

    /** workId 省略时返回全部部（兼容旧调用）。 */
    @GetMapping
    public Result<List<NovelPart>> list(@RequestParam(required = false) Long workId) {
        if (workId == null) {
            return Result.ok(novelPartRepository.findAllByOrderByOrderNumAscIdAsc());
        }
        return Result.ok(novelPartRepository.findByWorkIdOrderByOrderNumAscIdAsc(workId));
    }

    @PostMapping
    public Result<NovelPart> create(@RequestBody NovelPart body) {
        body.setId(null);
        if (body.getWorkId() == null) {
            throw new IllegalArgumentException("workId is required");
        }
        if (!workRepository.existsById(body.getWorkId())) {
            throw new NotFoundException("work not found: " + body.getWorkId());
        }
        if (body.getOrderNum() == null) body.setOrderNum(1);
        if (body.getVolumeEnabled() == null) body.setVolumeEnabled(Boolean.TRUE);
        NovelPart saved = novelPartRepository.save(body);
        partService.ensureImplicitVolume(saved);
        workService.touch(saved.getWorkId());
        return Result.ok(saved);
    }

    @PutMapping("/{id}")
    public Result<NovelPart> update(@PathVariable Long id, @RequestBody NovelPart body) {
        NovelPart existing = novelPartRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("part not found: " + id));
        if (body.getWorkId() != null) existing.setWorkId(body.getWorkId());
        if (body.getTitle() != null) existing.setTitle(body.getTitle());
        if (body.getOrderNum() != null) existing.setOrderNum(body.getOrderNum());
        if (body.getVolumeEnabled() != null) {
            partService.validateVolumeToggle(id, body.getVolumeEnabled());
            existing.setVolumeEnabled(body.getVolumeEnabled());
        }
        NovelPart saved = novelPartRepository.save(existing);
        partService.ensureImplicitVolume(saved);
        workService.touch(saved.getWorkId());
        return Result.ok(saved);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!novelPartRepository.existsById(id)) {
            throw new NotFoundException("part not found: " + id);
        }
        workService.touchByPart(id);
        novelPartRepository.deleteById(id);
        return Result.ok(null);
    }
}
