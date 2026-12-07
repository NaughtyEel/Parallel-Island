package com.novel.assistant.controller;

import com.novel.assistant.config.ColorPalette;
import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.Character;
import com.novel.assistant.entity.CharacterRelation;
import com.novel.assistant.repository.CharacterRelationRepository;
import com.novel.assistant.repository.CharacterArtRepository;
import com.novel.assistant.repository.CharacterRepository;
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
@RequestMapping("/api/character")
public class CharacterController {

    private final CharacterRepository characterRepository;
    private final CharacterRelationRepository characterRelationRepository;
    private final CharacterArtRepository characterArtRepository;

    public CharacterController(CharacterRepository characterRepository,
                                CharacterRelationRepository characterRelationRepository,
                                CharacterArtRepository characterArtRepository) {
        this.characterRepository = characterRepository;
        this.characterRelationRepository = characterRelationRepository;
        this.characterArtRepository = characterArtRepository;
    }

    @GetMapping
    public Result<List<Character>> list() {
        return Result.ok(characterRepository.findAllByOrderByIdAsc());
    }

    @GetMapping("/{id}")
    public Result<Character> get(@PathVariable Long id) {
        Character c = characterRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("character not found: " + id));
        return Result.ok(c);
    }

    @PostMapping
    public Result<Character> create(@RequestBody Character body) {
        body.setId(null);
        body.setColor(ColorPalette.normalize(body.getColor(), body.getName(), null));
        if (body.getBackgroundStory() == null) {
            body.setBackgroundStory("");
        }
        return Result.ok(characterRepository.save(body));
    }

    @PutMapping("/{id}")
    public Result<Character> update(@PathVariable Long id, @RequestBody Character body) {
        Character existing = characterRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("character not found: " + id));
        if (body.getName() != null) existing.setName(body.getName());
        if (body.getBackgroundStory() != null) existing.setBackgroundStory(body.getBackgroundStory());
        if (body.getColor() != null) existing.setColor(body.getColor());
        return Result.ok(characterRepository.save(existing));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!characterRepository.existsById(id)) {
            throw new NotFoundException("character not found: " + id);
        }
        // 一并清掉该人物的设定稿与情绪图
        characterArtRepository.deleteByCharacterId(id);
        characterRepository.deleteById(id);
        return Result.ok(null);
    }

    /**
     * Bidirectional: all relations where this character is either side.
     */
    @GetMapping("/{id}/relations")
    public Result<List<CharacterRelation>> relations(@PathVariable Long id) {
        if (!characterRepository.existsById(id)) {
            throw new NotFoundException("character not found: " + id);
        }
        return Result.ok(characterRelationRepository.findByCharacterIdOrRelatedCharacterId(id, id));
    }

    @PostMapping("/relation")
    public Result<CharacterRelation> createRelation(@RequestBody CharacterRelation body) {
        body.setId(null);
        if (body.getRelationType() == null) body.setRelationType("");
        if (body.getDescription() == null) body.setDescription("");
        if (body.getCharacterId() == null || body.getRelatedCharacterId() == null) {
            throw new IllegalArgumentException("characterId and relatedCharacterId are required");
        }
        return Result.ok(characterRelationRepository.save(body));
    }

    @PutMapping("/relation/{id}")
    public Result<CharacterRelation> updateRelation(@PathVariable Long id, @RequestBody CharacterRelation body) {
        CharacterRelation existing = characterRelationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("relation not found: " + id));
        if (body.getCharacterId() != null) existing.setCharacterId(body.getCharacterId());
        if (body.getRelatedCharacterId() != null) existing.setRelatedCharacterId(body.getRelatedCharacterId());
        if (body.getRelationType() != null) existing.setRelationType(body.getRelationType());
        if (body.getDescription() != null) existing.setDescription(body.getDescription());
        return Result.ok(characterRelationRepository.save(existing));
    }

    @DeleteMapping("/relation/{id}")
    public Result<Void> deleteRelation(@PathVariable Long id) {
        if (!characterRelationRepository.existsById(id)) {
            throw new NotFoundException("relation not found: " + id);
        }
        characterRelationRepository.deleteById(id);
        return Result.ok(null);
    }
}
