package com.novel.assistant.repository;

import com.novel.assistant.entity.SegmentSuggestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SegmentSuggestionRepository extends JpaRepository<SegmentSuggestion, Long> {
    List<SegmentSuggestion> findBySegmentIdOrderByIdDesc(Long segmentId);
    long countBySegmentIdAndResolved(Long segmentId, Integer resolved);
    java.util.List<SegmentSuggestion> findBySegmentIdInOrderByIdDesc(java.util.Collection<Long> segmentIds);

    void deleteBySegmentId(Long segmentId);
}
