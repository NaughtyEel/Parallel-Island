package com.novel.assistant.service;

import com.novel.assistant.entity.NovelPart;
import com.novel.assistant.entity.NovelSection;
import com.novel.assistant.entity.NovelSegment;
import com.novel.assistant.entity.NovelVolume;
import com.novel.assistant.repository.NovelPartRepository;
import com.novel.assistant.repository.NovelSectionRepository;
import com.novel.assistant.repository.NovelSegmentRepository;
import com.novel.assistant.repository.NovelVolumeRepository;
import com.novel.assistant.repository.SegmentRelationRepository;
import com.novel.assistant.repository.WorkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 作品的“最后更新时间”聚合逻辑。
 *
 * 约定：作品下任何内容（作品本身、部、卷、大段落、片段、片段联系、世界观/人物关联）
 * 发生增删改，都要把该作品的 updated_at 刷成当前时间。
 */
@Service
public class WorkService {

    private final WorkRepository workRepository;
    private final NovelPartRepository novelPartRepository;
    private final NovelVolumeRepository novelVolumeRepository;
    private final NovelSectionRepository novelSectionRepository;
    private final NovelSegmentRepository novelSegmentRepository;
    private final SegmentRelationRepository segmentRelationRepository;

    public WorkService(WorkRepository workRepository,
                       NovelPartRepository novelPartRepository,
                       NovelVolumeRepository novelVolumeRepository,
                       NovelSectionRepository novelSectionRepository,
                       NovelSegmentRepository novelSegmentRepository,
                       SegmentRelationRepository segmentRelationRepository) {
        this.workRepository = workRepository;
        this.novelPartRepository = novelPartRepository;
        this.novelVolumeRepository = novelVolumeRepository;
        this.novelSectionRepository = novelSectionRepository;
        this.novelSegmentRepository = novelSegmentRepository;
        this.segmentRelationRepository = segmentRelationRepository;
    }

    public void touch(Long workId) {
        if (workId == null) return;
        workRepository.findById(workId).ifPresent(work -> {
            work.setUpdatedAt(System.currentTimeMillis());
            workRepository.save(work);
        });
    }

    public void touchByPart(Long partId) {
        touch(workIdOfPart(partId));
    }

    public void touchByVolume(Long volumeId) {
        if (volumeId == null) return;
        novelVolumeRepository.findById(volumeId)
                .map(NovelVolume::getPartId)
                .ifPresent(this::touchByPart);
    }

    public void touchBySection(Long sectionId) {
        if (sectionId == null) return;
        novelSectionRepository.findById(sectionId)
                .map(NovelSection::getVolumeId)
                .ifPresent(this::touchByVolume);
    }

    public void touchBySegment(Long segmentId) {
        if (segmentId == null) return;
        novelSegmentRepository.findById(segmentId)
                .map(NovelSegment::getSectionId)
                .ifPresent(this::touchBySection);
    }

    /** 片段删除后不能再按 id 反查，需在删除前先取到所属作品。 */
    public Long workIdOfPart(Long partId) {
        if (partId == null) return null;
        return novelPartRepository.findById(partId)
                .map(NovelPart::getWorkId)
                .orElse(null);
    }

    /**
     * 删除作品：先自下而上清掉片段（含片段联系）、大段落、卷、部，避免留下孤儿行。
     */
    @Transactional
    public void deleteWorkCascade(Long workId) {
        for (NovelPart part : novelPartRepository.findByWorkIdOrderByOrderNumAscIdAsc(workId)) {
            for (NovelVolume volume : novelVolumeRepository.findByPartIdOrderByOrderNumAscIdAsc(part.getId())) {
                for (NovelSection section : novelSectionRepository.findByVolumeIdOrderByOrderNumAsc(volume.getId())) {
                    for (NovelSegment segment : novelSegmentRepository.findBySectionIdOrderByOrderNumAscIdAsc(section.getId())) {
                        segmentRelationRepository.deleteByFromSegmentIdOrToSegmentId(segment.getId(), segment.getId());
                        novelSegmentRepository.deleteById(segment.getId());
                    }
                    novelSectionRepository.deleteById(section.getId());
                }
                novelVolumeRepository.deleteById(volume.getId());
            }
            novelPartRepository.deleteById(part.getId());
        }
        workRepository.deleteById(workId);
    }
}
