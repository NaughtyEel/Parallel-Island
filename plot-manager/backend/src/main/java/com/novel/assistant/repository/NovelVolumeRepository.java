package com.novel.assistant.repository;

import com.novel.assistant.entity.NovelVolume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NovelVolumeRepository extends JpaRepository<NovelVolume, Long> {
    List<NovelVolume> findByPartIdOrderByOrderNumAscIdAsc(Long partId);
}
