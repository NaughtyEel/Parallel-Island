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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
