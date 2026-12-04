package com.novel.assistant.repository;

import com.novel.assistant.entity.CharacterRelation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CharacterRelationRepository extends JpaRepository<CharacterRelation, Long> {
    List<CharacterRelation> findByCharacterIdOrRelatedCharacterId(Long characterId, Long relatedCharacterId);
}
