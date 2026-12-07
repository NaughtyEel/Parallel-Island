package com.novel.assistant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 片段建议（投稿）。游客也可以提交，开发者登录后查看、处理。
 */
@Entity
@Table(name = "segment_suggestion")
public class SegmentSuggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "segment_id", nullable = false)
    private Long segmentId;

    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;

    /** 提交者昵称，游客可留空，默认记“游客” */
    @Column(name = "author")
    private String author = "游客";

    @Column(name = "created_at")
    private Long createdAt;

    /** 兼容旧字段，不再使用 */
    @Column(name = "resolved")
    private Integer resolved = 0;

    /** 0 = 待看，1 = 采纳，2 = 驳回 */
    @Column(name = "status")
    private Integer status = 0;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSegmentId() {
        return segmentId;
    }

    public void setSegmentId(Long segmentId) {
        this.segmentId = segmentId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getResolved() {
        return resolved;
    }

    public void setResolved(Integer resolved) {
        this.resolved = resolved;
    }
}
