package com.novel.assistant.repository;

import com.novel.assistant.entity.NovelSegment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NovelSegmentRepository extends JpaRepository<NovelSegment, Long> {
    List<NovelSegment> findBySectionIdOrderByOrderNumAscIdAsc(Long sectionId);
    List<NovelSegment> findBySectionIdInOrderBySectionIdAscOrderNumAscIdAsc(List<Long> sectionIds);
    List<NovelSegment> findTop10ByUpdatedAtIsNotNullOrderByUpdatedAtDesc();
}
