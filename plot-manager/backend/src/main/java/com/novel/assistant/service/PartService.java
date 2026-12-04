package com.novel.assistant.service;

import com.novel.assistant.entity.NovelPart;
import com.novel.assistant.entity.NovelVolume;
import com.novel.assistant.repository.NovelPartRepository;
import com.novel.assistant.repository.NovelVolumeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 「卷」这个层级可以省略。
 *
 * 数据模型保持不变（大段落永远挂在某个卷下），当部被标记为 volumeEnabled=false 时，
 * 后端自动维护一个隐式卷，前端把卷的选择器和页签整个藏起来，
 * 用户看到的就是 部 -> 大段落 -> 片段。
 */
@Service
public class PartService {

    public static final String IMPLICIT_VOLUME_TITLE = "（不分卷）";

    private final NovelPartRepository novelPartRepository;
    private final NovelVolumeRepository novelVolumeRepository;

    public PartService(NovelPartRepository novelPartRepository,
                       NovelVolumeRepository novelVolumeRepository) {
        this.novelPartRepository = novelPartRepository;
        this.novelVolumeRepository = novelVolumeRepository;
    }

    /**
     * 关闭分卷前的校验：已经存在多个卷时不允许直接关掉，
     * 否则那些卷下面的大段落会在界面上彻底看不见。
     */
    public void validateVolumeToggle(Long partId, Boolean volumeEnabled) {
        if (!Boolean.FALSE.equals(volumeEnabled)) return;
        List<NovelVolume> volumes = novelVolumeRepository.findByPartIdOrderByOrderNumAscIdAsc(partId);
        if (volumes.size() > 1) {
            throw new IllegalArgumentException(
                    "该部下已有 " + volumes.size() + " 个卷，请先把卷删到只剩一个，再关闭分卷");
        }
    }

    /** 关闭分卷的部，保证至少有一个隐式卷供大段落挂载。 */
    public void ensureImplicitVolume(NovelPart part) {
        if (part == null || part.getId() == null) return;
        if (!Boolean.FALSE.equals(part.getVolumeEnabled())) return;
        List<NovelVolume> volumes = novelVolumeRepository.findByPartIdOrderByOrderNumAscIdAsc(part.getId());
        if (!volumes.isEmpty()) return;
        NovelVolume implicit = new NovelVolume();
        implicit.setPartId(part.getId());
        implicit.setTitle(IMPLICIT_VOLUME_TITLE);
        implicit.setOrderNum(1);
        implicit.setOpening("");
        implicit.setEnding("");
        novelVolumeRepository.save(implicit);
    }

    public NovelPart requirePart(Long id) {
        return novelPartRepository.findById(id).orElseThrow(
                () -> new com.novel.assistant.dto.NotFoundException("part not found: " + id));
    }
}
