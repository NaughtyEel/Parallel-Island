package com.novel.assistant.repository;

import com.novel.assistant.entity.SegmentRelation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SegmentRelationRepository extends JpaRepository<SegmentRelation, Long> {

    /**
     * All segment relations that involve at least one segment belonging to the given part.
     * A segment belongs to the part when its volume's part_id matches.
     */
    @Query("SELECT sr FROM SegmentRelation sr WHERE " +
            "sr.fromSegmentId IN (SELECT s.id FROM NovelSegment s WHERE s.sectionId IN " +
            "  (SELECT sec.id FROM NovelSection sec WHERE sec.volumeId IN " +
            "    (SELECT v.id FROM NovelVolume v WHERE v.partId = :partId))) " +
            "OR sr.toSegmentId IN (SELECT s.id FROM NovelSegment s WHERE s.sectionId IN " +
            "  (SELECT sec.id FROM NovelSection sec WHERE sec.volumeId IN " +
            "    (SELECT v.id FROM NovelVolume v WHERE v.partId = :partId)))")
    List<SegmentRelation> findByPartId(@Param("partId") Long partId);

    /** Delete all relations where the given segment is either source or target. */
    void deleteByFromSegmentIdOrToSegmentId(Long fromSegmentId, Long toSegmentId);
}
