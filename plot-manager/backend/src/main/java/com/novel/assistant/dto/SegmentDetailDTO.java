package com.novel.assistant.dto;

import com.novel.assistant.entity.Character;
import com.novel.assistant.entity.WorldView;

import java.util.ArrayList;
import java.util.List;

/**
 * Segment detail with resolved location name/color and associated world views / characters.
 */
public class SegmentDetailDTO {
    private Long id;
    private Long sectionId;
    private String title;
    private String description;
    private String backgroundStory;
    private Long locationId;
    private String locationName;
    private String locationColor;
    private Integer orderNum;
    private List<WorldView> worldViews = new ArrayList<>();
    private List<Character> characters = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSectionId() {
        return sectionId;
    }

    public void setSectionId(Long sectionId) {
        this.sectionId = sectionId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getBackgroundStory() {
        return backgroundStory;
    }

    public void setBackgroundStory(String backgroundStory) {
        this.backgroundStory = backgroundStory;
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

    public Integer getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(Integer orderNum) {
        this.orderNum = orderNum;
    }

    public List<WorldView> getWorldViews() {
        return worldViews;
    }

    public void setWorldViews(List<WorldView> worldViews) {
        this.worldViews = worldViews;
    }

    public List<Character> getCharacters() {
        return characters;
    }

    public void setCharacters(List<Character> characters) {
        this.characters = characters;
    }
}
