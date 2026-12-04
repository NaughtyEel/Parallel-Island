package com.novel.assistant.dto;

import com.novel.assistant.entity.NovelPart;
import com.novel.assistant.entity.SegmentRelation;

import java.util.ArrayList;
import java.util.List;

/**
 * Aggregated timeline data for one part:
 * { part, volumes:[{id,title,orderNum,segments:[...]}], segmentRelations:[...] }
 */
public class TimelineDTO {

    private NovelPart part;
    private List<VolumeNode> volumes = new ArrayList<>();
    private List<SegmentRelation> segmentRelations = new ArrayList<>();

    public static class VolumeNode {
        private Long id;
        private String title;
        private Integer orderNum;
        private String opening;
        private String ending;
        private List<SectionNode> sections = new ArrayList<>();
        private List<SegmentNode> segments = new ArrayList<>();

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public Integer getOrderNum() {
            return orderNum;
        }

        public void setOrderNum(Integer orderNum) {
            this.orderNum = orderNum;
        }

        public String getOpening() {
            return opening;
        }

        public void setOpening(String opening) {
            this.opening = opening;
        }

        public String getEnding() {
            return ending;
        }

        public void setEnding(String ending) {
            this.ending = ending;
        }

        public List<SectionNode> getSections() {
            return sections;
        }

        public void setSections(List<SectionNode> sections) {
            this.sections = sections;
        }

        public List<SegmentNode> getSegments() {
            return segments;
        }

        public void setSegments(List<SegmentNode> segments) {
            this.segments = segments;
        }
    }

    public static class SectionNode {
        private Long id;
        private String title;
        private String ending;
        private Integer orderNum;
        private List<SegmentNode> segments = new ArrayList<>();

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getEnding() {
            return ending;
        }

        public void setEnding(String ending) {
            this.ending = ending;
        }

        public Integer getOrderNum() {
            return orderNum;
        }

        public void setOrderNum(Integer orderNum) {
            this.orderNum = orderNum;
        }

        public List<SegmentNode> getSegments() {
            return segments;
        }

        public void setSegments(List<SegmentNode> segments) {
            this.segments = segments;
        }
    }

    public static class SegmentNode {
        private Long id;
        private String title;
        private Integer orderNum;
        private Long locationId;
        private String locationName;
        private String locationColor;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public Integer getOrderNum() {
            return orderNum;
        }

        public void setOrderNum(Integer orderNum) {
            this.orderNum = orderNum;
        }

        public Long getLocationId() {
            return locationId;
        }

        public void setLocationId(Long locationId) {
            this.locationId = locationId;
        }

        public String getLocationName() {
            return locationName;
        }

        public void setLocationName(String locationName) {
            this.locationName = locationName;
        }

        public String getLocationColor() {
            return locationColor;
        }

        public void setLocationColor(String locationColor) {
            this.locationColor = locationColor;
        }
    }

    public NovelPart getPart() {
        return part;
    }

    public void setPart(NovelPart part) {
        this.part = part;
    }

    public List<VolumeNode> getVolumes() {
        return volumes;
    }

    public void setVolumes(List<VolumeNode> volumes) {
        this.volumes = volumes;
    }

    public List<SegmentRelation> getSegmentRelations() {
        return segmentRelations;
    }

    public void setSegmentRelations(List<SegmentRelation> segmentRelations) {
        this.segmentRelations = segmentRelations;
    }
}
