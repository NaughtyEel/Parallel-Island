package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.entity.CharacterArt;
import com.novel.assistant.repository.CharacterArtRepository;
import com.novel.assistant.repository.CharacterRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
public class CharacterArtController {

    /** 设定稿默认三视图 */
    private static final String[] DEFAULT_SHEETS = {"正面", "侧面", "背面"};
    /** 情绪图默认两种 */
    private static final String[] DEFAULT_EMOTIONS = {"说话", "微笑"};

    private final CharacterArtRepository artRepository;
    private final CharacterRepository characterRepository;

    public CharacterArtController(CharacterArtRepository artRepository,
                                  CharacterRepository characterRepository) {
        this.artRepository = artRepository;
        this.characterRepository = characterRepository;
    }

    private void requireCharacter(Long characterId) {
        if (!characterRepository.existsById(characterId)) {
            throw new NotFoundException("character not found: " + characterId);
        }
    }

    /**
     * 首次访问时补上默认条目：三视图（正面/侧面/背面）与两种情绪（说话/微笑）。
     * 图片和说明留空，由用户自己填。
     */
    private void seedDefaults(Long characterId) {
        if (artRepository.countByCharacterIdAndCategory(characterId, CharacterArt.SHEET) == 0) {
            int i = 1;
            for (String name : DEFAULT_SHEETS) {
                CharacterArt art = new CharacterArt();
                art.setCharacterId(characterId);
                art.setCategory(CharacterArt.SHEET);
                art.setName(name);
                art.setCaption("");
                art.setImage("");
                art.setOrderNum(i++);
                artRepository.save(art);
            }
        }
        if (artRepository.countByCharacterIdAndCategory(characterId, CharacterArt.EMOTION) == 0) {
            int i = 1;
            for (String name : DEFAULT_EMOTIONS) {
                CharacterArt art = new CharacterArt();
                art.setCharacterId(characterId);
                art.setCategory(CharacterArt.EMOTION);
                art.setName(name);
                art.setCaption("");
                art.setImage("");
                art.setOrderNum(i++);
                artRepository.save(art);
            }
        }
    }

    @GetMapping("/api/character/{id}/arts")
    @Transactional
    public Result<List<CharacterArt>> list(@PathVariable Long id) {
        requireCharacter(id);
        seedDefaults(id);
        return Result.ok(artRepository.findByCharacterIdOrderByCategoryAscOrderNumAscIdAsc(id));
    }

    @PostMapping("/api/character/{id}/art")
    @Transactional
    public Result<CharacterArt> create(@PathVariable Long id, @RequestBody CharacterArt body) {
        requireCharacter(id);
        body.setId(null);
        body.setCharacterId(id);
        if (body.getCategory() == null || body.getCategory().isBlank()) {
            body.setCategory(CharacterArt.EMOTION);
        }
        if (body.getName() == null || body.getName().isBlank()) {
            body.setName(body.getCategory().equals(CharacterArt.SHEET) ? "新视图" : "新情绪");
        }
        if (body.getCaption() == null) body.setCaption("");
        if (body.getImage() == null) body.setImage("");
        if (body.getOrderNum() == null) {
            long n = artRepository.countByCharacterIdAndCategory(id, body.getCategory());
            body.setOrderNum((int) n + 1);
        }
        return Result.ok(artRepository.save(body));
    }

    @PutMapping("/api/character/art/{artId}")
    public Result<CharacterArt> update(@PathVariable Long artId, @RequestBody CharacterArt body) {
        CharacterArt existing = artRepository.findById(artId)
                .orElseThrow(() -> new NotFoundException("character art not found: " + artId));
        if (body.getName() != null) existing.setName(body.getName());
        if (body.getCaption() != null) existing.setCaption(body.getCaption());
        if (body.getImage() != null) existing.setImage(body.getImage());
        if (body.getOrderNum() != null) existing.setOrderNum(body.getOrderNum());
        if (body.getCategory() != null) existing.setCategory(body.getCategory());
        return Result.ok(artRepository.save(existing));
    }

    @DeleteMapping("/api/character/art/{artId}")
    public Result<Void> delete(@PathVariable Long artId) {
        if (!artRepository.existsById(artId)) {
            throw new NotFoundException("character art not found: " + artId);
        }
        artRepository.deleteById(artId);
        return Result.ok(null);
    }

    /** 删除人物时一并清掉素材（人物删除接口之外的手动清理入口） */
    @DeleteMapping("/api/character/{id}/arts")
    @Transactional
    public Result<Void> deleteAll(@PathVariable Long id) {
        artRepository.deleteByCharacterId(id);
        return Result.ok(null);
    }
}
