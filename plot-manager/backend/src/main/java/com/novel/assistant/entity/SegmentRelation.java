package com.novel.assistant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "segment_relation")
public class SegmentRelation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "from_segment_id", nullable = false)
    private Long fromSegmentId;

    @Column(name = "to_segment_id", nullable = false)
    private Long toSegmentId;

    @Column(name = "description")
    private String description = "";

    /** 1 = 带箭头连线，0 = 不带箭头（允许重合、不做偏移） */
    @Column(name = "arrow")
    private Integer arrow = 1;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFromSegmentId() {
        return fromSegmentId;
    }

    public void setFromSegmentId(Long fromSegmentId) {
        this.fromSegmentId = fromSegmentId;
    }

    public Long getToSegmentId() {
        return toSegmentId;
    }

    public void setToSegmentId(Long toSegmentId) {
        this.toSegmentId = toSegmentId;
    }

    public Integer getArrow() {
        return arrow;
    }

    public void setArrow(Integer arrow) {
        this.arrow = arrow;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
