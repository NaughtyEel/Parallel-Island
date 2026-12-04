package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.Work;
import com.novel.assistant.repository.WorkRepository;
import com.novel.assistant.service.WorkService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/work")
public class WorkController {

    private final WorkRepository workRepository;
    private final WorkService workService;

    public WorkController(WorkRepository workRepository, WorkService workService) {
        this.workRepository = workRepository;
        this.workService = workService;
    }

    @GetMapping
    public Result<List<Work>> list() {
        return Result.ok(workRepository.findAllByOrderByUpdatedAtDescIdAsc());
    }

    @GetMapping("/{id}")
    public Result<Work> get(@PathVariable Long id) {
        Work work = workRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("work not found: " + id));
        return Result.ok(work);
    }

    @PostMapping
    public Result<Work> create(@RequestBody Work body) {
        body.setId(null);
        if (body.getTitle() == null || body.getTitle().isBlank()) body.setTitle("新作品");
        if (body.getSynopsis() == null) body.setSynopsis("");
        long now = System.currentTimeMillis();
        body.setCreatedAt(now);
        body.setUpdatedAt(now);
        return Result.ok(workRepository.save(body));
    }

    @PutMapping("/{id}")
    public Result<Work> update(@PathVariable Long id, @RequestBody Work body) {
        Work existing = workRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("work not found: " + id));
        if (body.getTitle() != null) existing.setTitle(body.getTitle());
        if (body.getSynopsis() != null) existing.setSynopsis(body.getSynopsis());
        existing.setUpdatedAt(System.currentTimeMillis());
        return Result.ok(workRepository.save(existing));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public Result<Void> delete(@PathVariable Long id) {
        if (!workRepository.existsById(id)) {
            throw new NotFoundException("work not found: " + id);
        }
        workService.deleteWorkCascade(id);
        return Result.ok(null);
    }
}
