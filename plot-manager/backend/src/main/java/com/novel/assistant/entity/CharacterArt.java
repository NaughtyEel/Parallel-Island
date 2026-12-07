package com.novel.assistant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 人物的美术素材：设定稿（三视图）与不同情绪下的立绘。
 *
 * 单独建表的原因：image 字段可能是 data URL（几十到几百 KB），
 * 放进 character 表会让每次时序图查询都把图片一起读出来。
 */
@Entity
@Table(name = "character_art")
public class CharacterArt {

    public static final String SHEET = "SHEET";
    public static final String EMOTION = "EMOTION";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "character_id", nullable = false)
    private Long characterId;

    /** SHEET = 设定稿（三视图）；EMOTION = 情绪图 */
    @Column(name = "category", nullable = false)
    private String category;

    /** 设定稿为「正面/侧面/背面」；情绪图为「说话/微笑/…」 */
    @Column(name = "name")
    private String name;

    /** 图片下方的状态说明 */
    @Column(name = "caption", columnDefinition = "TEXT")
    private String caption = "";

    /** data URL 或 http(s) 图片地址 */
    @Column(name = "image", columnDefinition = "TEXT")
    private String image = "";

    @Column(name = "order_num")
    private Integer orderNum = 1;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCharacterId() {
        return characterId;
    }

    public void setCharacterId(Long characterId) {
        this.characterId = characterId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCaption() {
        return caption;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }
}
