package com.novel.assistant.repository;

import com.novel.assistant.entity.SegmentImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SegmentImageRepository extends JpaRepository<SegmentImage, Long> {
    List<SegmentImage> findBySegmentIdOrderByOrderNumAscIdAsc(Long segmentId);
    void deleteBySegmentId(Long segmentId);
}
