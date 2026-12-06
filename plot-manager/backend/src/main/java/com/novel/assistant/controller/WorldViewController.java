package com.novel.assistant.controller;

import com.novel.assistant.config.ColorPalette;
import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.WorldView;
import com.novel.assistant.repository.WorldViewRepository;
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
@RequestMapping("/api/world-view")
public class WorldViewController {

    private final WorldViewRepository worldViewRepository;

    public WorldViewController(WorldViewRepository worldViewRepository) {
        this.worldViewRepository = worldViewRepository;
    }

    @GetMapping
    public Result<List<WorldView>> list(@RequestParam(required = false) String type) {
        if (type == null || type.isBlank()) {
            return Result.ok(worldViewRepository.findAllByOrderByIdAsc());
        }
        return Result.ok(worldViewRepository.findByTypeOrderByIdAsc(type));
    }

    @GetMapping("/{id}")
    public Result<WorldView> get(@PathVariable Long id) {
        WorldView wv = worldViewRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("world view not found: " + id));
        return Result.ok(wv);
    }

    @PostMapping
    public Result<WorldView> create(@RequestBody WorldView body) {
        body.setId(null);
        body.setColor(ColorPalette.normalize(body.getColor(), body.getName(), null));
        if (body.getDescription() == null) {
            body.setDescription("");
        }
        return Result.ok(worldViewRepository.save(body));
    }

    @PutMapping("/{id}")
    public Result<WorldView> update(@PathVariable Long id, @RequestBody WorldView body) {
        WorldView existing = worldViewRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("world view not found: " + id));
        if (body.getType() != null) existing.setType(body.getType());
        if (body.getName() != null) existing.setName(body.getName());
        if (body.getDescription() != null) existing.setDescription(body.getDescription());
        if (body.getColor() != null) existing.setColor(body.getColor());
        return Result.ok(worldViewRepository.save(existing));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!worldViewRepository.existsById(id)) {
            throw new NotFoundException("world view not found: " + id);
        }
        worldViewRepository.deleteById(id);
        return Result.ok(null);
    }
}
