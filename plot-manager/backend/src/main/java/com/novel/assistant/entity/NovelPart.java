package com.novel.assistant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "novel_part")
public class NovelPart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "work_id")
    private Long workId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "order_num")
    private Integer orderNum = 1;

    /** true = 部下面分卷；false = 省略卷层，大段落直接挂在部下的隐式卷里 */
    @Column(name = "volume_enabled")
    private Boolean volumeEnabled = Boolean.TRUE;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getWorkId() {
        return workId;
    }

    public void setWorkId(Long workId) {
        this.workId = workId;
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

    public Boolean getVolumeEnabled() {
        return volumeEnabled;
    }

    public void setVolumeEnabled(Boolean volumeEnabled) {
        this.volumeEnabled = volumeEnabled;
    }
}
