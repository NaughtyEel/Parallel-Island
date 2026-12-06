package com.novel.assistant.config;

import com.novel.assistant.entity.Character;
import com.novel.assistant.entity.WorldView;
import com.novel.assistant.repository.CharacterRepository;
import com.novel.assistant.repository.WorldViewRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时把历史遗留的“默认蓝”设定重新分配到配色盘，避免所有旧条目一个颜色。
 */
@Component
public class ColorNormalizer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ColorNormalizer.class);

    private final CharacterRepository characterRepository;
    private final WorldViewRepository worldViewRepository;

    public ColorNormalizer(CharacterRepository characterRepository,
                           WorldViewRepository worldViewRepository) {
        this.characterRepository = characterRepository;
        this.worldViewRepository = worldViewRepository;
    }

    @Override
    public void run(String... args) {
        int changed = 0;
        for (Character c : characterRepository.findAll()) {
            if (ColorPalette.isLegacy(c.getColor())) {
                c.setColor(ColorPalette.normalize(c.getColor(), c.getName(), c.getId()));
                characterRepository.save(c);
                changed++;
            }
        }
        for (WorldView w : worldViewRepository.findAll()) {
            if (ColorPalette.isLegacy(w.getColor())) {
                w.setColor(ColorPalette.normalize(w.getColor(), w.getName(), w.getId()));
                worldViewRepository.save(w);
                changed++;
            }
        }
        if (changed > 0) {
            log.info("ColorNormalizer: 已为 {} 条设定重新分配配色", changed);
        }
    }
}
