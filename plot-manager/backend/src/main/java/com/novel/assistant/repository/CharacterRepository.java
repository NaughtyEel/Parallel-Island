package com.novel.assistant.repository;

import com.novel.assistant.entity.Character;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CharacterRepository extends JpaRepository<Character, Long> {
    List<Character> findAllByOrderByIdAsc();
}
