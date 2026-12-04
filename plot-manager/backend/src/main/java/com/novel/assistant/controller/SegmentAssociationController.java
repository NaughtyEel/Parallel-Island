package com.novel.assistant.controller;

import com.novel.assistant.dto.AssociationRequest;
import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.Character;
import com.novel.assistant.entity.NovelSegment;
import com.novel.assistant.entity.WorldView;
import com.novel.assistant.repository.CharacterRepository;
import com.novel.assistant.repository.NovelSegmentRepository;
import com.novel.assistant.repository.WorldViewRepository;
import com.novel.assistant.service.WorkService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/segment/{id}")
public class SegmentAssociationController {

    private final NovelSegmentRepository novelSegmentRepository;
    private final WorldViewRepository worldViewRepository;
    private final CharacterRepository characterRepository;
    private final WorkService workService;

    public SegmentAssociationController(NovelSegmentRepository novelSegmentRepository,
                                        WorldViewRepository worldViewRepository,
                                        CharacterRepository characterRepository,
                                        WorkService workService) {
        this.novelSegmentRepository = novelSegmentRepository;
        this.worldViewRepository = worldViewRepository;
        this.characterRepository = characterRepository;
        this.workService = workService;
    }

    // ---- World view associations ----

    @GetMapping("/world-views")
    @Transactional(readOnly = true)
    public Result<List<WorldView>> listWorldViews(@PathVariable Long id) {
        NovelSegment s = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        return Result.ok(new ArrayList<>(s.getWorldViews()));
    }

    @PostMapping("/world-view")
    @Transactional
    public Result<List<WorldView>> addWorldView(@PathVariable Long id, @RequestBody AssociationRequest body) {
        if (body.getWorldViewId() == null) {
            throw new IllegalArgumentException("worldViewId is required");
        }
        NovelSegment s = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        WorldView wv = worldViewRepository.findById(body.getWorldViewId())
                .orElseThrow(() -> new NotFoundException("world view not found: " + body.getWorldViewId()));
        s.getWorldViews().add(wv);
        novelSegmentRepository.save(s);
        workService.touchBySegment(id);
        return Result.ok(new ArrayList<>(s.getWorldViews()));
    }

    @DeleteMapping("/world-view/{worldViewId}")
    @Transactional
    public Result<List<WorldView>> removeWorldView(@PathVariable Long id, @PathVariable Long worldViewId) {
        NovelSegment s = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        boolean removed = s.getWorldViews().removeIf(wv -> wv.getId().equals(worldViewId));
        if (!removed) {
            throw new NotFoundException("association not found: segment=" + id + " worldView=" + worldViewId);
        }
        novelSegmentRepository.save(s);
        workService.touchBySegment(id);
        return Result.ok(new ArrayList<>(s.getWorldViews()));
    }

    // ---- Character associations ----

    @GetMapping("/characters")
    @Transactional(readOnly = true)
    public Result<List<Character>> listCharacters(@PathVariable Long id) {
        NovelSegment s = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        return Result.ok(new ArrayList<>(s.getCharacters()));
    }

    @PostMapping("/character")
    @Transactional
    public Result<List<Character>> addCharacter(@PathVariable Long id, @RequestBody AssociationRequest body) {
        if (body.getCharacterId() == null) {
            throw new IllegalArgumentException("characterId is required");
        }
        NovelSegment s = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        Character c = characterRepository.findById(body.getCharacterId())
                .orElseThrow(() -> new NotFoundException("character not found: " + body.getCharacterId()));
        s.getCharacters().add(c);
        novelSegmentRepository.save(s);
        workService.touchBySegment(id);
        return Result.ok(new ArrayList<>(s.getCharacters()));
    }

    @DeleteMapping("/character/{characterId}")
    @Transactional
    public Result<List<Character>> removeCharacter(@PathVariable Long id, @PathVariable Long characterId) {
        NovelSegment s = novelSegmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("segment not found: " + id));
        boolean removed = s.getCharacters().removeIf(c -> c.getId().equals(characterId));
        if (!removed) {
            throw new NotFoundException("association not found: segment=" + id + " character=" + characterId);
        }
        novelSegmentRepository.save(s);
        workService.touchBySegment(id);
        return Result.ok(new ArrayList<>(s.getCharacters()));
    }
}
