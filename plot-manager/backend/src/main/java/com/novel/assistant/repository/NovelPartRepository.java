package com.novel.assistant.repository;

import com.novel.assistant.entity.NovelPart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NovelPartRepository extends JpaRepository<NovelPart, Long> {
    List<NovelPart> findAllByOrderByOrderNumAscIdAsc();
    List<NovelPart> findByWorkIdOrderByOrderNumAscIdAsc(Long workId);
}
