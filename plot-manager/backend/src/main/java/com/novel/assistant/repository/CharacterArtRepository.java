package com.novel.assistant.repository;

import com.novel.assistant.entity.CharacterArt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CharacterArtRepository extends JpaRepository<CharacterArt, Long> {

    List<CharacterArt> findByCharacterIdOrderByCategoryAscOrderNumAscIdAsc(Long characterId);

    List<CharacterArt> findByCharacterIdAndCategoryOrderByOrderNumAscIdAsc(Long characterId, String category);

    long countByCharacterIdAndCategory(Long characterId, String category);

    void deleteByCharacterId(Long characterId);
}
