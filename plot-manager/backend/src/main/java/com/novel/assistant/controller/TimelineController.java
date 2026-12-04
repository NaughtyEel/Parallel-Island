package com.novel.assistant.controller;

import com.novel.assistant.dto.NotFoundException;
import com.novel.assistant.dto.Result;
import com.novel.assistant.dto.TimelineDTO;
import com.novel.assistant.entity.NovelPart;
import com.novel.assistant.entity.NovelSection;
import com.novel.assistant.entity.NovelSegment;
import com.novel.assistant.entity.NovelVolume;
import com.novel.assistant.entity.WorldView;
import com.novel.assistant.repository.NovelPartRepository;
import com.novel.assistant.repository.NovelSectionRepository;
import com.novel.assistant.repository.NovelSegmentRepository;
import com.novel.assistant.repository.NovelVolumeRepository;
import com.novel.assistant.repository.SegmentRelationRepository;
import com.novel.assistant.repository.WorldViewRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/novel/part")
public class TimelineController {

    private final NovelPartRepository novelPartRepository;
    private final NovelVolumeRepository novelVolumeRepository;
    private final NovelSectionRepository novelSectionRepository;
    private final NovelSegmentRepository novelSegmentRepository;
    private final SegmentRelationRepository segmentRelationRepository;
    private final WorldViewRepository worldViewRepository;

    public TimelineController(NovelPartRepository novelPartRepository,
                              NovelVolumeRepository novelVolumeRepository,
                              NovelSectionRepository novelSectionRepository,
                              NovelSegmentRepository novelSegmentRepository,
                              SegmentRelationRepository segmentRelationRepository,
                              WorldViewRepository worldViewRepository) {
        this.novelPartRepository = novelPartRepository;
        this.novelVolumeRepository = novelVolumeRepository;
        this.novelSectionRepository = novelSectionRepository;
        this.novelSegmentRepository = novelSegmentRepository;
        this.segmentRelationRepository = segmentRelationRepository;
        this.worldViewRepository = worldViewRepository;
    }

    @GetMapping("/{id}/timeline")
    @Transactional(readOnly = true)
    public Result<TimelineDTO> timeline(@PathVariable Long id) {
        NovelPart part = novelPartRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("part not found: " + id));

        // 查询所有卷
        List<NovelVolume> volumes = novelVolumeRepository.findByPartIdOrderByOrderNumAscIdAsc(id);
        List<Long> volumeIds = volumes.stream().map(NovelVolume::getId).collect(Collectors.toList());

        // 查询所有大段落（按卷分组）
        List<NovelSection> sections = new ArrayList<>();
        for (Long vid : volumeIds) {
            sections.addAll(novelSectionRepository.findByVolumeIdOrderByOrderNumAsc(vid));
        }
        Map<Long, List<NovelSection>> sectionsByVolume = sections.stream()
                .collect(Collectors.groupingBy(NovelSection::getVolumeId));
        List<Long> sectionIds = sections.stream().map(NovelSection::getId).collect(Collectors.toList());

        // 查询所有片段（按大段落分组）
        List<NovelSegment> segments = sectionIds.isEmpty()
                ? new ArrayList<>()
                : novelSegmentRepository.findBySectionIdInOrderBySectionIdAscOrderNumAscIdAsc(sectionIds);
        Map<Long, List<NovelSegment>> segmentsBySection = segments.stream()
                .collect(Collectors.groupingBy(NovelSegment::getSectionId));

        // 解析所有地点
        Map<Long, WorldView> locationMap = new HashMap<>();
        for (NovelSegment s : segments) {
            if (s.getLocationId() != null && !locationMap.containsKey(s.getLocationId())) {
                worldViewRepository.findById(s.getLocationId())
                        .ifPresent(wv -> locationMap.put(wv.getId(), wv));
            }
        }

        TimelineDTO dto = new TimelineDTO();
        dto.setPart(part);

        List<TimelineDTO.VolumeNode> volumeNodes = new ArrayList<>();
        for (NovelVolume v : volumes) {
            TimelineDTO.VolumeNode vn = new TimelineDTO.VolumeNode();
            vn.setId(v.getId());
            vn.setTitle(v.getTitle());
            vn.setOrderNum(v.getOrderNum());
            vn.setOpening(v.getOpening());
            vn.setEnding(v.getEnding());

            // 构建大段落节点
            List<TimelineDTO.SectionNode> sectionNodes = new ArrayList<>();
            for (NovelSection sec : sectionsByVolume.getOrDefault(v.getId(), new ArrayList<>())) {
                TimelineDTO.SectionNode sn = new TimelineDTO.SectionNode();
                sn.setId(sec.getId());
                sn.setTitle(sec.getTitle());
                sn.setEnding(sec.getEnding());
                sn.setOrderNum(sec.getOrderNum());

                // 构建片段节点
                List<TimelineDTO.SegmentNode> segNodes = new ArrayList<>();
                for (NovelSegment s : segmentsBySection.getOrDefault(sec.getId(), new ArrayList<>())) {
                    TimelineDTO.SegmentNode segNode = new TimelineDTO.SegmentNode();
                    segNode.setId(s.getId());
                    segNode.setTitle(s.getTitle());
                    segNode.setOrderNum(s.getOrderNum());
                    segNode.setLocationId(s.getLocationId());
                    if (s.getLocationId() != null) {
                        WorldView loc = locationMap.get(s.getLocationId());
                        if (loc != null) {
                            segNode.setLocationName(loc.getName());
                            segNode.setLocationColor(loc.getColor());
                        }
                    }
                    segNodes.add(segNode);
                }
                sn.setSegments(segNodes);
                sectionNodes.add(sn);
            }
            vn.setSections(sectionNodes);
            volumeNodes.add(vn);
        }
        dto.setVolumes(volumeNodes);
        dto.setSegmentRelations(segmentRelationRepository.findByPartId(id));

        return Result.ok(dto);
    }
}
